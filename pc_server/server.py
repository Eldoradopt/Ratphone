#!/usr/bin/env python3
"""
Servidor PC Air Mouse (Wi-Fi)
Recebe comandos TCP/IP da app Android e controla o cursor do rato
"""

import socket
import pyautogui
import sys
import threading
import os
import subprocess

# Importações opcionais para QR code
try:
    import qrcode
    from PIL import Image
    QR_AVAILABLE = True
except ImportError:
    QR_AVAILABLE = False
    print("Aviso: qrcode ou Pillow não disponível. QR code desabilitado.")
    print("Use o IP manualmente para conectar.")

# Configuração
SERVICE_NAME = "Ratphone Air Mouse"
HOST = '0.0.0.0'  # Escutar em todas as interfaces
PORT = 5000  # Porta TCP

# Segurança PyAutoGUI
pyautogui.FAILSAFE = True  # Mover rato para o canto para sair
pyautogui.PAUSE = 0.01  # Pequena pausa entre comandos

class AirMouseServer:
    def __init__(self):
        self.running = False
        self.server_sock = None
        self.client_sock = None

    def get_local_ip(self):
        """Obtém o endereço IP local do PC"""
        try:
            # Conectar a um servidor externo para descobrir o IP local
            s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            s.connect(("8.8.8.8", 80))
            local_ip = s.getsockname()[0]
            s.close()
            return local_ip
        except:
            return "127.0.0.1"

    def show_qr_code(self, ip):
        """Salva QR code como imagem e abre"""
        if not QR_AVAILABLE:
            print("QR code não disponível (qrcode ou Pillow não instalado)")
            print(f"Use o IP manualmente: {ip}:{PORT}")
            return

        try:
            # Criar QR code
            qr_data = f"{ip}:{PORT}"
            qr = qrcode.QRCode(version=1, box_size=10, border=5)
            qr.add_data(qr_data)
            qr.make(fit=True)
            img = qr.make_image(fill_color="black", back_color="white")

            # Salvar imagem
            qr_path = os.path.join(os.path.dirname(__file__), "qr_code.png")
            img.save(qr_path)
            print(f"✓ QR code salvo em: {qr_path}")
            print(f"  Dados: {qr_data}")

            # Abrir imagem com visualizador padrão
            if os.name == 'nt':  # Windows
                os.startfile(qr_path)
            elif os.name == 'posix':  # Linux/Mac
                subprocess.run(['xdg-open', qr_path])

            print("✓ QR code aberto em visualizador de imagens")

        except Exception as e:
            print(f"Erro ao gerar QR code: {e}")
            print(f"Use o IP manualmente: {ip}:{PORT}")

    def start(self):
        """Inicia o servidor TCP"""
        try:
            local_ip = self.get_local_ip()

            print("=" * 50)
            print("Ratphone Air Mouse - Servidor PC (Wi-Fi)")
            print("=" * 50)
            print()
            print(f"Nome do Serviço: {SERVICE_NAME}")
            print(f"Endereço IP: {local_ip}")
            print(f"Porta TCP: {PORT}")
            print()
            print("📱 No telemóvel Android:")
            print(f"   1. Conecte-se à mesma rede Wi-Fi do PC")
            print(f"   2. Na app, insira o IP: {local_ip}")
            print(f"   3. Porta: {PORT}")
            print()
            print("📷 Para QR Code:")
            print("   Pressione 'q' para mostrar QR code")
            print()
            print("Pressione Ctrl+C para parar o servidor")
            print("-" * 50)

            self.running = True

            # Criar socket TCP
            self.server_sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
            self.server_sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            self.server_sock.bind((HOST, PORT))
            self.server_sock.listen(1)

            print(f"✓ Servidor iniciado em {HOST}:{PORT}")
            print("A aguardar ligação...")
            print()
            print("Pressione 'q' para mostrar QR code ou Ctrl+C para sair")
            print()

            while self.running:
                try:
                    # Set socket timeout to allow checking for 'q' key
                    self.server_sock.settimeout(0.5)
                    try:
                        # Aceitar ligação
                        self.client_sock, client_info = self.server_sock.accept()
                        print(f"✓ Ligação aceita de: {client_info}")
                        print(f"  Endereço remoto: {client_info[0]}")
                        print(f"  Porta remota: {client_info[1]}")
                        print("Pronto para receber comandos...")
                        print()

                        # Criar thread para lidar com o cliente
                        client_thread = threading.Thread(
                            target=self.handle_client,
                            args=(self.client_sock, client_info)
                        )
                        client_thread.daemon = True
                        client_thread.start()

                    except socket.timeout:
                        # Timeout normal, permite verificar por tecla 'q'
                        try:
                            import msvcrt
                            if msvcrt.kbhit() and msvcrt.getch() == b'q':
                                print("\nGerando QR code...")
                                self.show_qr_code(local_ip)
                                print("Servidor continua aguardando conexões...")
                                print()
                        except ImportError:
                            # Não Windows - input simples
                            pass

                except KeyboardInterrupt:
                    print("\n\nA encerrar servidor...")
                    self.running = False
                    break
                except Exception as e:
                    print(f"Erro ao aceitar ligação: {e}")
                    if self.running:
                        continue
                    break

        except Exception as e:
            print(f"❌ Erro ao iniciar servidor: {e}")
            import traceback
            traceback.print_exc()
            sys.exit(1)
        finally:
            self.stop()

    def handle_client(self, client_sock, client_info):
        """Lida com comunicação com um cliente"""
        try:
            buffer = ""
            while self.running:
                try:
                    # Receber dados
                    data = client_sock.recv(1024)
                    if not data:
                        break

                    # Descodificar e processar
                    buffer += data.decode('utf-8')

                    # Processar comandos completos (separados por nova linha)
                    while '\n' in buffer:
                        line, buffer = buffer.split('\n', 1)
                        command = line.strip()
                        if command:
                            self.process_command(command)

                except Exception as e:
                    print(f"Erro ao receber dados: {e}")
                    break

        except Exception as e:
            print(f"Erro no handler do cliente: {e}")
        finally:
            print(f"Cliente {client_info} desconectado")
            client_sock.close()

    def process_command(self, command):
        """Processa um comando recebido"""
        try:
            # Comando de movimento: m<dx>,<dy>
            if command.startswith('m'):
                parts = command[1:].split(',')
                if len(parts) == 2:
                    dx = int(parts[0])
                    dy = int(parts[1])
                    pyautogui.moveRel(dx, dy)
                    print(f"Mover: dx={dx}, dy={dy}")

            # Clique esquerdo: cl
            elif command == 'cl':
                pyautogui.click()
                print("Clique esquerdo")

            # Clique direito: cr
            elif command == 'cr':
                pyautogui.rightClick()
                print("Clique direito")

            # Scroll: sc<delta>
            elif command.startswith('sc'):
                delta = int(command[2:])
                pyautogui.scroll(delta)
                print(f"Scroll: {delta}")

            # Ativar laser pointer: lon
            elif command == 'lon':
                print("Laser pointer ativado (simulação - cursor normal)")

            # Desativar laser pointer: loff
            elif command == 'loff':
                print("Laser pointer desativado (simulação - cursor normal)")

            # Atualizar laser: l<length>,<angle>
            elif command.startswith('l'):
                parts = command[1:].split(',')
                if len(parts) == 2:
                    length = float(parts[0])
                    angle = float(parts[1])
                    print(f"Laser atualizado: length={length}, angle={angle} (simulação)")

            # Definir cor do laser: lc<color>
            elif command.startswith('lc'):
                color = command[2:]
                print(f"Cor do laser definida: {color} (simulação)")

            # Atualização de sensibilidade: s<valor>
            elif command.startswith('s'):
                sensitivity = float(command[1:])
                print(f"Sensibilidade: {sensitivity}")

            else:
                print(f"Comando desconhecido: {command}")

        except Exception as e:
            print(f"Erro ao processar comando '{command}': {e}")

    def stop(self):
        """Para o servidor e limpa recursos"""
        self.running = False
        if self.client_sock:
            self.client_sock.close()
        if self.server_sock:
            self.server_sock.close()
        print("Servidor encerrado")

def main():
    server = AirMouseServer()
    server.start()

if __name__ == "__main__":
    main()
