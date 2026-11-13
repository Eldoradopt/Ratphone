import tkinter as tk
from tkinter import ttk, messagebox
import threading
import sys
from server import AirMouseServer

class RatphoneGUI:
    def __init__(self):
        self.root = tk.Tk()
        self.root.title("Ratphone Air Mouse Server")
        self.root.geometry("500x450")
        self.root.resizable(False, False)
        
        self.server = AirMouseServer()
        self.running = False
        
        self.setup_ui()
        
    def setup_ui(self):
        """Configura a interface gráfica"""
        # Frame principal
        main_frame = ttk.Frame(self.root, padding="20")
        main_frame.pack(fill=tk.BOTH, expand=True)
        
        # Título
        title_label = ttk.Label(
            main_frame,
            text="Ratphone Air Mouse",
            font=("Arial", 16, "bold")
        )
        title_label.pack(pady=(0, 20))
        
        # Status
        self.status_frame = ttk.LabelFrame(main_frame, text="Status", padding="10")
        self.status_frame.pack(fill=tk.X, pady=(0, 10))
        
        self.status_label = ttk.Label(self.status_frame, text="Parado", foreground="red")
        self.status_label.pack()
        
        self.ip_label = ttk.Label(self.status_frame, text="IP: --")
        self.ip_label.pack()
        
        self.port_label = ttk.Label(self.status_frame, text="Porta: 5000")
        self.port_label.pack()
        
        # Botões
        button_frame = ttk.Frame(main_frame)
        button_frame.pack(fill=tk.X, pady=(0, 10))
        
        self.start_button = ttk.Button(
            button_frame,
            text="Iniciar Servidor",
            command=self.start_server
        )
        self.start_button.pack(fill=tk.X, pady=(0, 5))
        
        self.stop_button = ttk.Button(
            button_frame,
            text="Parar Servidor",
            command=self.stop_server,
            state=tk.DISABLED
        )
        self.stop_button.pack(fill=tk.X, pady=(0, 5))
        
        self.qr_button = ttk.Button(
            button_frame,
            text="Mostrar QR Code",
            command=self.show_qr,
            state=tk.DISABLED
        )
        self.qr_button.pack(fill=tk.X)
        
        # Informações
        info_frame = ttk.LabelFrame(main_frame, text="Informações", padding="10")
        info_frame.pack(fill=tk.BOTH, expand=True)
        
        info_text = """Instruções:
1. Conecte o telefone à mesma rede Wi-Fi
2. No telefone, abra a app Ratphone
3. Use o IP acima ou escaneie o QR code
4. Comece a controlar o rato!"""
        
        info_label = ttk.Label(info_frame, text=info_text, justify=tk.LEFT)
        info_label.pack()
        
        # Auto-start checkbox
        self.autostart_var = tk.BooleanVar()
        autostart_check = ttk.Checkbutton(
            main_frame,
            text="Iniciar automaticamente com Windows",
            variable=self.autostart_var,
            command=self.toggle_autostart
        )
        autostart_check.pack(pady=(10, 0))
        
    def start_server(self):
        """Inicia o servidor"""
        if not self.running:
            self.running = True
            self.start_button.config(state=tk.DISABLED)
            self.stop_button.config(state=tk.NORMAL)
            self.qr_button.config(state=tk.NORMAL)
            self.status_label.config(text="Rodando", foreground="green")
            
            # Obter IP
            ip = self.server.get_local_ip()
            self.ip_label.config(text=f"IP: {ip}")
            
            # Iniciar em thread separada
            server_thread = threading.Thread(target=self.server.start)
            server_thread.daemon = True
            server_thread.start()
            
    def stop_server(self):
        """Para o servidor"""
        if self.running:
            self.running = False
            self.server.stop()
            self.start_button.config(state=tk.NORMAL)
            self.stop_button.config(state=tk.DISABLED)
            self.qr_button.config(state=tk.DISABLED)
            self.status_label.config(text="Parado", foreground="red")
            self.ip_label.config(text="IP: --")
            
    def show_qr(self):
        """Mostra QR code"""
        if self.running:
            ip = self.server.get_local_ip()
            self.server.show_qr_code(ip)
        else:
            messagebox.showwarning("Aviso", "Inicie o servidor primeiro")
            
    def toggle_autostart(self):
        """Alterna auto-start"""
        try:
            import winreg
            exe_path = sys.executable
            
            if self.autostart_var.get():
                # Adicionar ao startup
                key = winreg.OpenKey(
                    winreg.HKEY_CURRENT_USER,
                    "Software\\Microsoft\\Windows\\CurrentVersion\\Run",
                    0,
                    winreg.KEY_SET_VALUE
                )
                winreg.SetValueEx(key, "RatphoneServer", 0, exe_path)
                winreg.CloseKey(key)
            else:
                # Remover do startup
                try:
                    key = winreg.OpenKey(
                        winreg.HKEY_CURRENT_USER,
                        "Software\\Microsoft\\Windows\\CurrentVersion\\Run",
                        0,
                        winreg.KEY_SET_VALUE
                    )
                    winreg.DeleteValue(key, "RatphoneServer")
                    winreg.CloseKey(key)
                except:
                    pass
        except:
            pass
            
    def run(self):
        """Executa a GUI"""
        self.root.mainloop()

if __name__ == "__main__":
    app = RatphoneGUI()
    app.run()
