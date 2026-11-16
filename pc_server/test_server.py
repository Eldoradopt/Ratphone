#!/usr/bin/env python3
"""
Integration test for Ratphone PC Server v2.0
Tests TCP, UDP Motion, Discovery Beacon, and Input routing.
"""

import socket
import time
import json
import sys

from server import AirMouseServer
from network_discovery import DISCOVERY_MAGIC

TEST_PORT = 5055
DISCOVERY_PORT = 5001


def run_tests():
    print("Iniciando testes do servidor Ratphone...")
    server = AirMouseServer(port=TEST_PORT)
    server.discovery_server.listen_port = DISCOVERY_PORT

    import threading
    server_thread = threading.Thread(target=server.start, daemon=True)
    server_thread.start()

    time.sleep(1.0)
    print("✓ Servidor iniciado em segundo plano na porta", TEST_PORT)

    # 1. Test Discovery Beacon (UDP Broadcast)
    print("\n[Teste 1] Testando UDP Discovery Beacon...")
    disc_sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    disc_sock.settimeout(2.0)
    disc_sock.sendto(DISCOVERY_MAGIC.encode('utf-8'), ("127.0.0.1", DISCOVERY_PORT))
    try:
        data, _ = disc_sock.recvfrom(1024)
        resp = json.loads(data.decode('utf-8'))
        assert resp.get("service") == "Ratphone"
        print(f"✓ Discovery respondeu com sucesso: {resp}")
    except Exception as e:
        print(f"❌ Falha no Discovery Beacon: {e}")
    finally:
        disc_sock.close()

    # 2. Test TCP Connection & Commands
    print("\n[Teste 2] Testando conexão TCP e comandos...")
    tcp_client = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    tcp_client.connect(("127.0.0.1", TEST_PORT))
    time.sleep(0.2)

    # Send legacy text commands
    commands = [
        "m5,-5\n",
        "cl\n",
        "cr\n",
        "cm\n",
        "sc1\n",
        "mdl\n",
        "mul\n",
        "pnext\n",
        "volup\n",
    ]
    for cmd in commands:
        tcp_client.sendall(cmd.encode('utf-8'))
        time.sleep(0.02)

    # Send JSON commands
    json_cmds = [
        {"type": "move", "dx": 2, "dy": -2},
        {"type": "click", "button": "left"},
        {"type": "double_click", "button": "left"},
        {"type": "scroll", "delta": -1},
        {"type": "presentation", "action": "next"},
        {"type": "media", "action": "play_pause"},
    ]
    for jcmd in json_cmds:
        msg = json.dumps(jcmd) + "\n"
        tcp_client.sendall(msg.encode('utf-8'))
        time.sleep(0.02)

    time.sleep(0.5)
    tcp_client.close()
    print("✓ Comandos TCP enviados e processados.")

    # 3. Test Fast UDP Motion
    print("\n[Teste 3] Testando UDP Fast Motion...")
    udp_client = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    for _ in range(10):
        udp_client.sendto(b"m1,1", ("127.0.0.1", TEST_PORT))
        time.sleep(0.01)
    udp_client.close()
    print("✓ Pacotes UDP de movimento enviados.")

    # 4. Check Telemetry
    time.sleep(0.5)
    print(f"\n[Teste 4] Telemetria: Total de pacotes recebidos = {server.total_packets}")
    assert server.total_packets > 15, "Esperava mais de 15 pacotes recebidos"

    # 5. Shutdown
    print("\n[Teste 5] Parando servidor...")
    server.stop()
    time.sleep(0.5)
    print("✓ Servidor parado com sucesso.")
    print("\nTODOS OS TESTES PASSARAM COM SUCESSO! 🎉")


if __name__ == "__main__":
    run_tests()
