#!/usr/bin/env python3
"""
Ratphone Air Mouse Server (v2.0)
High-performance PC server for Android Air Mouse.
Supports TCP (reliable commands) + UDP (low-latency streaming) + UDP LAN Discovery.
"""

import socket
import sys
import threading
import os
import json
import time

from input_controller import InputController
from network_discovery import get_best_local_ip, get_network_interfaces, DiscoveryBeaconServer
from laser_overlay import LaserManager

# Optional QR code imports
try:
    import qrcode
    from PIL import Image
    QR_AVAILABLE = True
except ImportError:
    QR_AVAILABLE = False

DEFAULT_HOST = '0.0.0.0'
DEFAULT_PORT = 5000
DISCOVERY_PORT = 5001


class AirMouseServer:
    def __init__(self, host=DEFAULT_HOST, port=DEFAULT_PORT):
        self.host = host
        self.port = port
        self.running = False

        self.input_ctrl = InputController()
        self.laser_manager = LaserManager()
        self.discovery_server = DiscoveryBeaconServer(tcp_port=self.port, udp_port=self.port)

        self.tcp_sock = None
        self.udp_sock = None
        self.bt_sock = None
        self.client_sock = None
        self.bt_client_sock = None
        self.connected_client = None

        # Telemetry & Metrics
        self.total_packets = 0
        self.packet_count_window = 0
        self.last_metrics_time = time.time()
        self.current_pps = 0  # Packets per second

        # Callbacks for GUI integration
        self.on_client_connect_cb = None
        self.on_client_disconnect_cb = None
        self.on_metrics_cb = None
        self.on_log_cb = None

        # Threads
        self.tcp_thread = None
        self.udp_thread = None
        self.bt_thread = None
        self.metrics_thread = None

    def log(self, message: str):
        """Unified logging function"""
        if self.on_log_cb:
            try:
                self.on_log_cb(message)
            except Exception:
                pass
        print(message)

    def get_local_ip(self):
        """Get best available local IPv4 address"""
        return get_best_local_ip()

    def get_all_interfaces(self):
        """Get all network interfaces with recommendations"""
        return get_network_interfaces()

    def generate_qr_image(self, ip=None):
        """Generate QR code as a PIL Image object — deep link for the Ratphone app"""
        if not QR_AVAILABLE:
            return None
        if not ip:
            ip = self.get_local_ip()
        # Deep link: ratphone://connect?ip=X&port=Y
        # → Android opens Ratphone directly (bypasses Google Lens web search)
        qr_data = f"ratphone://connect?ip={ip}&port={self.port}"
        qr = qrcode.QRCode(version=1, box_size=8, border=3)
        qr.add_data(qr_data)
        qr.make(fit=True)
        return qr.make_image(fill_color="black", back_color="white")

    def show_qr_code(self, ip=None):
        """Save QR code image and open in default viewer (backward compatibility)"""
        if not QR_AVAILABLE:
            self.log("Aviso: qrcode ou Pillow não disponível.")
            return

        if not ip:
            ip = self.get_local_ip()

        try:
            img = self.generate_qr_image(ip)
            qr_path = os.path.join(os.path.dirname(__file__), "qr_code.png")
            img.save(qr_path)
            self.log(f"✓ QR code salvo em: {qr_path} ({ip}:{self.port})")

            if os.name == 'nt':
                os.startfile(qr_path)
            elif sys.platform == 'darwin':
                import subprocess
                subprocess.run(['open', qr_path])
            else:
                import subprocess
                subprocess.run(['xdg-open', qr_path])
        except Exception as e:
            self.log(f"Erro ao exibir QR code: {e}")

    def start(self):
        """Starts TCP, UDP, and Discovery servers"""
        if self.running:
            return

        self.running = True
        local_ip = self.get_local_ip()

        self.log("=" * 60)
        self.log(f"Ratphone Air Mouse Server v2.0")
        self.log(f"✓ IP Recomendado: {local_ip}")
        self.log(f"✓ Porta TCP/UDP:  {self.port}")
        self.log("=" * 60)

        # 1. Start UDP Discovery Responder
        self.discovery_server.start()

        # 2. Start UDP Fast Motion Receiver
        self.udp_thread = threading.Thread(target=self._run_udp_server, daemon=True, name="UDPMotionServer")
        self.udp_thread.start()

        # 3. Start Bluetooth RFCOMM Server (optional)
        self.bt_thread = threading.Thread(target=self._run_bluetooth_server, daemon=True, name="BluetoothRFCOMMServer")
        self.bt_thread.start()

        # 4. Start Telemetry Thread
        self.metrics_thread = threading.Thread(target=self._run_metrics_loop, daemon=True, name="MetricsLoop")
        self.metrics_thread.start()

        # 5. Run TCP Server
        self._run_tcp_server()

    def _run_udp_server(self):
        """Fast UDP socket for low-latency motion streaming"""
        try:
            self.udp_sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            self.udp_sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            self.udp_sock.bind((self.host, self.port))
            self.udp_sock.settimeout(0.5)
            self.log(f"✓ UDP Motion Server ativo na porta {self.port}")
        except Exception as e:
            self.log(f"Aviso UDP: Não foi possível iniciar socket UDP na porta {self.port}: {e}")
            return

        while self.running:
            try:
                data, addr = self.udp_sock.recvfrom(2048)
                if not data:
                    continue
                cmd_str = data.decode('utf-8', errors='ignore').strip()
                if cmd_str:
                    self.total_packets += 1
                    self.packet_count_window += 1
                    self.process_command(cmd_str)
            except socket.timeout:
                continue
            except Exception:
                if not self.running:
                    break

    def _run_bluetooth_server(self):
        """Optional Bluetooth RFCOMM server (Channel 1 / SPP)"""
        if not hasattr(socket, "AF_BLUETOOTH") or not hasattr(socket, "BTPROTO_RFCOMM"):
            self.log("ℹ️ Bluetooth RFCOMM não suportado nesta versão de Python.")
            return

        try:
            self.bt_sock = socket.socket(socket.AF_BLUETOOTH, socket.SOCK_STREAM, socket.BTPROTO_RFCOMM)
            bind_addr = getattr(socket, "BDADDR_ANY", "00:00:00:00:00:00")
            self.bt_sock.bind((bind_addr, 1))
            self.bt_sock.listen(1)
            self.bt_sock.settimeout(1.0)
            self.log("✓ Bluetooth RFCOMM ativo (Canal 1) - Aguardando emparelhamento/ligação...")

            while self.running:
                try:
                    bt_client, bt_info = self.bt_sock.accept()
                    self.bt_client_sock = bt_client
                    bt_addr = bt_info[0] if isinstance(bt_info, tuple) and bt_info else str(bt_info)
                    self.log(f"✓ Cliente Bluetooth conectado: {bt_addr}")

                    if self.on_client_connect_cb:
                        try:
                            self.on_client_connect_cb(f"BT ({bt_addr})", 1)
                        except Exception:
                            pass

                    self._handle_tcp_client(bt_client, (f"BT:{bt_addr}", 1))
                except socket.timeout:
                    continue
                except Exception as e:
                    if self.running:
                        self.log(f"Aviso Bluetooth accept: {e}")
                    break
        except Exception as e:
            self.log(f"ℹ️ Bluetooth RFCOMM indisponível neste PC: {e}")
        finally:
            if self.bt_sock:
                try:
                    self.bt_sock.close()
                except Exception:
                    pass
                self.bt_sock = None

    def _run_tcp_server(self):
        """TCP server for reliable commands and backward compatibility"""
        try:
            self.tcp_sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
            self.tcp_sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            self.tcp_sock.bind((self.host, self.port))
            self.tcp_sock.listen(2)
            self.tcp_sock.settimeout(1.0)
            self.log(f"✓ TCP Server ativo na porta {self.port} - Aguardando conexão...")

            while self.running:
                try:
                    client_sock, client_info = self.tcp_sock.accept()
                    # Disable Nagle's algorithm for sub-millisecond dispatch
                    try:
                        client_sock.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
                    except Exception:
                        pass

                    self.client_sock = client_sock
                    self.connected_client = client_info
                    self.log(f"✓ Cliente conectado: {client_info[0]}:{client_info[1]}")

                    if self.on_client_connect_cb:
                        try:
                            self.on_client_connect_cb(client_info[0], client_info[1])
                        except Exception:
                            pass

                    self._handle_tcp_client(client_sock, client_info)

                except socket.timeout:
                    continue
                except Exception as e:
                    if self.running:
                        self.log(f"Aviso TCP accept: {e}")
                    break

        except Exception as e:
            self.log(f"❌ Erro fatal no servidor TCP: {e}")
        finally:
            self.stop()

    def _handle_tcp_client(self, client_sock, client_info):
        """Handles commands received over TCP"""
        buffer = ""
        try:
            while self.running:
                data = client_sock.recv(2048)
                if not data:
                    break

                self.total_packets += 1
                self.packet_count_window += 1

                buffer += data.decode('utf-8', errors='ignore')
                while '\n' in buffer:
                    line, buffer = buffer.split('\n', 1)
                    command = line.strip()
                    if command:
                        self.process_command(command)

        except Exception as e:
            self.log(f"Conexão finalizada ({client_info[0]}): {e}")
        finally:
            try:
                client_sock.close()
            except Exception:
                pass
            self.client_sock = None
            self.connected_client = None
            self.input_ctrl.release_all()
            self.log(f"Cliente {client_info[0]} desconectado")

            if self.on_client_disconnect_cb:
                try:
                    self.on_client_disconnect_cb()
                except Exception:
                    pass

    def _run_metrics_loop(self):
        """Calculates PPS (Packets Per Second) for UI telemetry"""
        while self.running:
            time.sleep(1.0)
            now = time.time()
            elapsed = now - self.last_metrics_time
            if elapsed >= 0.9:
                self.current_pps = int(self.packet_count_window / elapsed)
                self.packet_count_window = 0
                self.last_metrics_time = now

                if self.on_metrics_cb:
                    try:
                        self.on_metrics_cb(self.current_pps, self.total_packets)
                    except Exception:
                        pass

    def process_command(self, command: str):
        """Route JSON or legacy text commands"""
        try:
            if command.startswith('{'):
                self._process_json(command)
            else:
                self._process_text(command)
        except Exception as e:
            # Avoid continuous print exceptions in fast loops
            pass

    def _process_json(self, json_str: str):
        try:
            cmd = json.loads(json_str)
            cmd_type = cmd.get("type")

            if cmd_type == "move":
                dx = cmd.get("dx", 0)
                dy = cmd.get("dy", 0)
                self.input_ctrl.move_rel(dx, dy)

            elif cmd_type == "move_abs":
                rx = cmd.get("x", 0.5)
                ry = cmd.get("y", 0.5)
                self.input_ctrl.move_abs(rx, ry)

            elif cmd_type == "click":
                button = cmd.get("button", "left")
                self.input_ctrl.click(button)

            elif cmd_type == "double_click":
                button = cmd.get("button", "left")
                self.input_ctrl.double_click(button)

            elif cmd_type == "mouse_down":
                button = cmd.get("button", "left")
                self.input_ctrl.mouse_down(button)

            elif cmd_type == "mouse_up":
                button = cmd.get("button", "left")
                self.input_ctrl.mouse_up(button)

            elif cmd_type == "scroll":
                dy = cmd.get("delta", cmd.get("dy", 0))
                dx = cmd.get("dx", 0)
                self.input_ctrl.scroll(delta_y=dy, delta_x=dx)

            elif cmd_type == "presentation":
                action = cmd.get("action", "")
                self.input_ctrl.presentation_action(action)

            elif cmd_type == "media":
                action = cmd.get("action", "")
                self.input_ctrl.media_action(action)

            elif cmd_type == "type_text":
                text = cmd.get("text", "")
                self.input_ctrl.type_text(text)

            elif cmd_type == "macro":
                action = cmd.get("action", "key_combo")
                keys = cmd.get("keys", [])
                self.input_ctrl.execute_macro(action, keys)

            elif cmd_type == "laser":
                action = cmd.get("action")
                if action == "enable":
                    color = cmd.get("color", "#FF0000")
                    style = cmd.get("style", "dot")
                    size = cmd.get("size", 12)
                    self.laser_manager.enable(color=color, style=style, size=size)
                elif action == "disable":
                    self.laser_manager.disable()
                elif action == "update":
                    length = cmd.get("length", 100)
                    angle = cmd.get("angle", 0)
                    self.laser_manager.update(length, angle)

            elif cmd_type == "laser_color":
                color = cmd.get("color", "#FF0000")
                style = cmd.get("style", "dot")
                size = cmd.get("size", 12)
                self.laser_manager.set_config(color=color, style=style, size=size)

            elif cmd_type == "profile_changed":
                name = cmd.get("name", "Perfil")
                laser_color = cmd.get("laser_color", "#FF0000")
                laser_style = cmd.get("laser_style", "dot")
                self.log(f"🐭 Perfil Ativado pelo Telemóvel: '{name}' (Laser: {laser_style}, Cor: {laser_color})")
                self.laser_manager.set_config(color=laser_color, style=laser_style)

            elif cmd_type == "key_down":
                key = cmd.get("key", "")
                if key:
                    self.input_ctrl.key_down(key)

            elif cmd_type == "key_up":
                key = cmd.get("key", "")
                if key:
                    self.input_ctrl.key_up(key)

        except json.JSONDecodeError:
            self._process_text(json_str)

    def _process_text(self, command: str):
        # Motion relative: m<dx>,<dy>
        if command.startswith('m'):
            if command.startswith('md'):
                # Mouse down: mdl, mdr, mdm
                b = command[2:]
                btn = "left" if b == "l" else ("right" if b == "r" else "middle")
                self.input_ctrl.mouse_down(btn)
                return
            elif command.startswith('mu'):
                # Mouse up: mul, mur, mum
                b = command[2:]
                btn = "left" if b == "l" else ("right" if b == "r" else "middle")
                self.input_ctrl.mouse_up(btn)
                return

            parts = command[1:].split(',')
            if len(parts) == 2:
                try:
                    dx = int(parts[0])
                    dy = int(parts[1])
                    self.input_ctrl.move_rel(dx, dy)
                except ValueError:
                    pass

        # Clicks
        elif command == 'cl':
            self.input_ctrl.click("left")
        elif command == 'cr':
            self.input_ctrl.click("right")
        elif command == 'cm':
            self.input_ctrl.click("middle")
        elif command == 'cdl':
            self.input_ctrl.double_click("left")

        # Scroll: sc<delta>
        elif command.startswith('sc'):
            try:
                delta = int(command[2:])
                self.input_ctrl.scroll(delta_y=delta)
            except ValueError:
                pass

        # Laser commands
        elif command == 'lon':
            self.laser_manager.enable()
        elif command == 'loff':
            self.laser_manager.disable()
        elif command.startswith('lc'):
            self.laser_manager.set_color(command[2:])
        elif command.startswith('l'):
            parts = command[1:].split(',')
            if len(parts) == 2:
                try:
                    length = float(parts[0])
                    angle = float(parts[1])
                    self.laser_manager.update(length, angle)
                except ValueError:
                    pass

        # Presentation shortcuts
        elif command.startswith('p'):
            action = command[1:]
            self.input_ctrl.presentation_action(action)

        # Media shortcuts
        elif command in ('volup', 'voldown', 'volmute', 'playpause'):
            self.input_ctrl.media_action(command)

        # Gamepad fast key down/up: kd<key> / ku<key>
        elif command.startswith('kd'):
            self.input_ctrl.key_down(command[2:])
        elif command.startswith('ku'):
            self.input_ctrl.key_up(command[2:])

    def stop(self):
        """Stops all server services and cleans up sockets"""
        if not self.running:
            return

        self.running = False
        self.discovery_server.stop()
        self.laser_manager.disable()
        self.input_ctrl.release_all()

        if self.client_sock:
            try:
                self.client_sock.close()
            except Exception:
                pass
            self.client_sock = None

        if self.tcp_sock:
            try:
                self.tcp_sock.close()
            except Exception:
                pass
            self.tcp_sock = None

        if self.bt_client_sock:
            try:
                self.bt_client_sock.close()
            except Exception:
                pass
            self.bt_client_sock = None

        if self.bt_sock:
            try:
                self.bt_sock.close()
            except Exception:
                pass
            self.bt_sock = None

        if self.udp_sock:
            try:
                self.udp_sock.close()
            except Exception:
                pass
            self.udp_sock = None

        self.log("Servidor finalizado")


def main():
    server = AirMouseServer()
    try:
        server.start()
    except KeyboardInterrupt:
        server.stop()


if __name__ == "__main__":
    main()
