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
import json
import math

# Importações opcionais para QR code
try:
    import qrcode
    from PIL import Image
    QR_AVAILABLE = True
except ImportError:
    QR_AVAILABLE = False
    print("Aviso: qrcode ou Pillow não disponível. QR code desabilitado.")
    print("Use o IP manualmente para conectar.")

# Importações opcionais para Laser Pointer (Windows)
try:
    import tkinter as tk
    import win32gui
    import win32con
    import win32api
    LASER_AVAILABLE = True
except ImportError:
    LASER_AVAILABLE = False
    print("Aviso: pywin32 não disponível. Laser pointer desabilitado.")
    print("Instale com: pip install pywin32")

# Configuração
SERVICE_NAME = "Ratphone Air Mouse"
HOST = '0.0.0.0'  # Escutar em todas as interfaces
PORT = 5000  # Porta TCP

# Segurança PyAutoGUI
pyautogui.FAILSAFE = True  # Mover rato para o canto para sair
pyautogui.PAUSE = 0.01  # Pequena pausa entre comandos

class LaserManager:
    """Gerencia o overlay window do laser pointer"""
    def __init__(self):
        self.root = None
        self.canvas = None
        self.laser_line = None
        self.enabled = False
        self.color = "#FF0000"
        self.length = 100
        self.angle = 0
        self.cursor_hidden = False

    def create_overlay(self):
        """Cria janela overlay transparente"""
        if not LASER_AVAILABLE:
            return False

        try:
            self.root = tk.Tk()
            self.root.attributes('-alpha', 0.3)  # Semi-transparente
            self.root.attributes('-topmost', True)  # Sempre no topo
            self.root.overrideredirect(True)  # Sem bordas
            self.root.attributes('-transparentcolor', 'white')

            # Janela em tela cheia
            screen_width = self.root.winfo_screenwidth()
            screen_height = self.root.winfo_screenheight()
            self.root.geometry(f"{screen_width}x{screen_height}")

            # Canvas para desenhar
            self.canvas = tk.Canvas(self.root, width=screen_width, height=screen_height,
                                   bg='white', highlightthickness=0)
            self.canvas.pack()

            # Esconder cursor original
            self.canvas.config(cursor='none')
            return True
        except Exception as e:
            print(f"Erro ao criar overlay: {e}")
            return False

    def enable(self, color="#FF0000", length=100):
        """Ativa laser pointer"""
        if not LASER_AVAILABLE:
            print("Laser não disponível (pywin32 não instalado)")
            return

        if not self.root:
            if not self.create_overlay():
                return

        self.enabled = True
        self.color = color
        self.length = length

        # Esconder cursor do sistema
        self.hide_system_cursor()

        # Atualizar laser
        self.update_laser()

    def disable(self):
        """Desativa laser pointer"""
        self.enabled = False

        # Mostrar cursor do sistema
        self.show_system_cursor()

        if self.root:
            try:
                self.root.destroy()
            except:
                pass
            self.root = None
            self.canvas = None

    def update(self, length, angle):
        """Atualiza posição/tamanho do laser"""
        self.length = length
        self.angle = angle
        if self.enabled:
            self.update_laser()

    def set_color(self, color):
        """Define cor do laser"""
        self.color = color
        if self.enabled:
            self.update_laser()

    def update_laser(self):
        """Atualiza visual do laser"""
        if not self.canvas or not self.enabled:
            return

        try:
            # Limpar canvas
            self.canvas.delete("all")

            # Obter posição atual do cursor
            cursor_x, cursor_y = pyautogui.position()

            # Calcular posição final da linha laser
            angle_rad = math.radians(self.angle)
            end_x = cursor_x + self.length * math.cos(angle_rad)
            end_y = cursor_y + self.length * math.sin(angle_rad)

            # Desenhar linha laser
            self.canvas.create_line(cursor_x, cursor_y, end_x, end_y,
                                   fill=self.color, width=3, arrow=tk.LAST)

            # Desenhar ponto no cursor
            self.canvas.create_oval(cursor_x-5, cursor_y-5, cursor_x+5, cursor_y+5,
                                   fill=self.color, outline=self.color)
        except Exception as e:
            print(f"Erro ao atualizar laser: {e}")

    def hide_system_cursor(self):
        """Esconde cursor do sistema (Windows)"""
        if not LASER_AVAILABLE or self.cursor_hidden:
            return
        try:
            win32api.ShowCursor(False)
            self.cursor_hidden = True
        except:
            pass

    def show_system_cursor(self):
        """Mostra cursor do sistema (Windows)"""
        if not LASER_AVAILABLE or not self.cursor_hidden:
            return
        try:
            win32api.ShowCursor(True)
            self.cursor_hidden = False
        except:
            pass

class AirMouseServer:
    def __init__(self):
        self.running = False
        self.server_sock = None
        self.client_sock = None
        self.laser_manager = LaserManager()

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

            print("=" * 60)
            print("Ratphone Air Mouse - Servidor PC")
            print("=" * 60)
            print()
            print("📱 Para conectar o telefone:")
            print(f"   1. Conecte-se à mesma rede Wi-Fi do PC")
            print(f"   2. Abra a app Ratphone no telefone")
            print(f"   3. Insira o IP: {local_ip}")
            print(f"   4. Porta: {PORT}")
            print()
            print("📷 Para QR Code:")
            print("   Pressione 'q' para mostrar QR code")
            print()
            print("⚙️  Configuração:")
            print(f"   IP: {local_ip}")
            print(f"   Porta: {PORT}")
            print()
            print("Pressione Ctrl+C para parar")
            print("=" * 60)
            print()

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
        """Processa um comando recebido (texto ou JSON)"""
        try:
            # Tentar processar como JSON primeiro
            if command.startswith('{'):
                self.process_json_command(command)
            else:
                # Fallback para protocolo de texto antigo
                self.process_text_command(command)
        except Exception as e:
            print(f"Erro ao processar comando '{command}': {e}")

    def process_json_command(self, json_str):
        """Processa comando JSON"""
        try:
            command = json.loads(json_str)
            cmd_type = command.get("type")

            if cmd_type == "move":
                dx = command.get("dx", 0)
                dy = command.get("dy", 0)
                pyautogui.moveRel(dx, dy)
                print(f"JSON Mover: dx={dx}, dy={dy}")

            elif cmd_type == "click":
                button = command.get("button", "left")
                if button == "left":
                    pyautogui.click()
                    print("JSON Clique esquerdo")
                elif button == "right":
                    pyautogui.rightClick()
                    print("JSON Clique direito")

            elif cmd_type == "scroll":
                delta = command.get("delta", 0)
                pyautogui.scroll(delta)
                print(f"JSON Scroll: {delta}")

            elif cmd_type == "laser":
                action = command.get("action")
                if action == "enable":
                    color = command.get("color", "#FF0000")
                    length = command.get("length", 100)
                    self.laser_manager.enable(color, length)
                    print(f"JSON Laser ativado: cor={color}, length={length}")
                elif action == "disable":
                    self.laser_manager.disable()
                    print("JSON Laser desativado")
                elif action == "update":
                    length = command.get("length", 100)
                    angle = command.get("angle", 0)
                    self.laser_manager.update(length, angle)
                    print(f"JSON Laser atualizado: length={length}, angle={angle}")

            elif cmd_type == "laser_color":
                color = command.get("color", "#FF0000")
                self.laser_manager.set_color(color)
                print(f"JSON Cor do laser: {color}")

            else:
                print(f"JSON Comando desconhecido: {cmd_type}")

        except json.JSONDecodeError as e:
            print(f"Erro ao decodificar JSON: {e}")
            # Fallback para texto
            self.process_text_command(json_str)
        except Exception as e:
            print(f"Erro ao processar comando JSON: {e}")

    def process_text_command(self, command):
        """Processa comando de texto (legado)"""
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
                self.laser_manager.enable()
                print("Laser pointer ativado")

            # Desativar laser pointer: loff
            elif command == 'loff':
                self.laser_manager.disable()
                print("Laser pointer desativado")

            # Atualizar laser: l<length>,<angle>
            elif command.startswith('l'):
                parts = command[1:].split(',')
                if len(parts) == 2:
                    length = float(parts[0])
                    angle = float(parts[1])
                    self.laser_manager.update(length, angle)
                    print(f"Laser atualizado: length={length}, angle={angle}")

            # Definir cor do laser: lc<color>
            elif command.startswith('lc'):
                color = command[2:]
                self.laser_manager.set_color(color)
                print(f"Cor do laser definida: {color}")

            # Atualização de sensibilidade: s<valor>
            elif command.startswith('s'):
                sensitivity = float(command[1:])
                print(f"Sensibilidade: {sensitivity}")

            else:
                print(f"Comando desconhecido: {command}")

        except Exception as e:
            print(f"Erro ao processar comando texto '{command}': {e}")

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
