#!/usr/bin/env python3
"""
Ratphone Air Mouse Server - Modern Desktop GUI (v2.0)
Features:
- Live Embedded QR Code (dynamic interface selection)
- Multi-Adapter Wi-Fi detection
- Real-time Connection Telemetry (PPS, client IP, packet counts)
- System Tray minimization (background operation)
- Auto-start on Windows boot toggle
"""

import tkinter as tk
from tkinter import ttk, messagebox
import threading
import sys
import os
import winreg
from PIL import Image, ImageTk, ImageDraw

from server import AirMouseServer
from network_discovery import get_network_interfaces

# Optional System Tray
try:
    import pystray
    from pystray import MenuItem as item
    TRAY_AVAILABLE = True
except ImportError:
    TRAY_AVAILABLE = False


def create_tray_icon_image():
    """Generates an in-memory 64x64 app icon for the system tray"""
    img = Image.new('RGBA', (64, 64), color=(0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Rounded mouse body
    d.rounded_rectangle([12, 8, 52, 56], radius=16, fill='#2563EB')
    # Button divider line
    d.line([32, 10, 32, 28], fill='#FFFFFF', width=2)
    # Mouse wheel
    d.rounded_rectangle([29, 16, 35, 26], radius=3, fill='#F59E0B')
    return img


class RatphoneGUI:
    def __init__(self):
        self.root = tk.Tk()
        self.root.title("Ratphone Air Mouse Server")
        self.root.geometry("620x560")
        self.root.minsize(580, 520)

        self.server = AirMouseServer()
        self.server_thread = None
        self.running = False

        self.tray_icon = None
        self.qr_photo = None
        self.selected_ip = self.server.get_local_ip()

        # Connect server telemetry callbacks to UI
        self.server.on_client_connect_cb = self._on_client_connect
        self.server.on_client_disconnect_cb = self._on_client_disconnect
        self.server.on_metrics_cb = self._on_metrics_update

        self._setup_styles()
        self._setup_ui()
        self._init_tray()

        # Window close event -> minimize to tray
        self.root.protocol("WM_DELETE_WINDOW", self.on_close_window)

    def _setup_styles(self):
        self.style = ttk.Style()
        self.style.theme_use("clam")

        # Custom styles for badges and cards
        self.style.configure("Title.TLabel", font=("Segoe UI", 16, "bold"), foreground="#1E293B")
        self.style.configure("Subtitle.TLabel", font=("Segoe UI", 9), foreground="#64748B")
        self.style.configure("Card.TFrame", background="#FFFFFF", relief="flat")
        self.style.configure("Header.TLabel", font=("Segoe UI", 10, "bold"), foreground="#334155")
        self.style.configure("Value.TLabel", font=("Segoe UI", 10), foreground="#0F172A")
        self.style.configure("BadgeGreen.TLabel", font=("Segoe UI", 9, "bold"), foreground="#15803D", background="#DCFCE7")
        self.style.configure("BadgeRed.TLabel", font=("Segoe UI", 9, "bold"), foreground="#B91C1C", background="#FEE2E2")
        self.style.configure("BadgeBlue.TLabel", font=("Segoe UI", 9, "bold"), foreground="#1D4ED8", background="#DBEAFE")

    def _setup_ui(self):
        container = ttk.Frame(self.root, padding="16")
        container.pack(fill=tk.BOTH, expand=True)

        # Header section
        header_frame = ttk.Frame(container)
        header_frame.pack(fill=tk.X, pady=(0, 12))

        title_label = ttk.Label(header_frame, text="🐭 Ratphone Air Mouse", style="Title.TLabel")
        title_label.pack(anchor="w")

        sub_label = ttk.Label(header_frame, text="Servidor PC para controlo remoto de rato e apresentações", style="Subtitle.TLabel")
        sub_label.pack(anchor="w")

        # Main content: Left panel (Controls & Telemetry) + Right panel (Live QR Code)
        content_frame = ttk.Frame(container)
        content_frame.pack(fill=tk.BOTH, expand=True)

        left_pane = ttk.Frame(content_frame)
        left_pane.pack(side=tk.LEFT, fill=tk.BOTH, expand=True, padx=(0, 10))

        right_pane = ttk.LabelFrame(content_frame, text="QR Code de Conexão", padding="10")
        right_pane.pack(side=tk.RIGHT, fill=tk.BOTH, padx=(10, 0))

        # --- Left Pane: Status & Settings Cards ---

        # Status Card
        status_card = ttk.LabelFrame(left_pane, text="Estado do Servidor", padding="12")
        status_card.pack(fill=tk.X, pady=(0, 10))

        row1 = ttk.Frame(status_card)
        row1.pack(fill=tk.X, pady=2)
        ttk.Label(row1, text="Estado:").pack(side=tk.LEFT)
        self.status_badge = ttk.Label(row1, text=" PARADO ", style="BadgeRed.TLabel", padding=(6, 2))
        self.status_badge.pack(side=tk.RIGHT)

        row2 = ttk.Frame(status_card)
        row2.pack(fill=tk.X, pady=2)
        ttk.Label(row2, text="Cliente Ativo:").pack(side=tk.LEFT)
        self.client_label = ttk.Label(row2, text="Nenhum", style="Value.TLabel")
        self.client_label.pack(side=tk.RIGHT)

        row3 = ttk.Frame(status_card)
        row3.pack(fill=tk.X, pady=2)
        ttk.Label(row3, text="Tráfego (PPS):").pack(side=tk.LEFT)
        self.pps_label = ttk.Label(row3, text="0 pkt/s", style="Value.TLabel")
        self.pps_label.pack(side=tk.RIGHT)

        # Network Selection Card
        net_card = ttk.LabelFrame(left_pane, text="Configuração de Rede", padding="12")
        net_card.pack(fill=tk.X, pady=(0, 10))

        ttk.Label(net_card, text="Interface de Rede:").pack(anchor="w", pady=(0, 4))
        self.adapter_combo = ttk.Combobox(net_card, state="readonly")
        self.adapter_combo.pack(fill=tk.X, pady=(0, 8))
        self.adapter_combo.bind("<<ComboboxSelected>>", self._on_adapter_selected)
        self._populate_adapters()

        port_frame = ttk.Frame(net_card)
        port_frame.pack(fill=tk.X)
        ttk.Label(port_frame, text="Porta TCP / UDP:").pack(side=tk.LEFT)
        self.port_entry = ttk.Entry(port_frame, width=8)
        self.port_entry.insert(0, str(self.server.port))
        self.port_entry.pack(side=tk.RIGHT)

        # Action Buttons
        btn_frame = ttk.Frame(left_pane)
        btn_frame.pack(fill=tk.X, pady=(0, 10))

        self.btn_toggle = ttk.Button(btn_frame, text="▶ Iniciar Servidor", command=self.toggle_server)
        self.btn_toggle.pack(fill=tk.X, pady=(0, 6))

        self.btn_minimize = ttk.Button(btn_frame, text="📥 Minimizar para Bandeja", command=self.minimize_to_tray)
        self.btn_minimize.pack(fill=tk.X)

        # Autostart checkbox
        self.autostart_var = tk.BooleanVar(value=self._check_autostart_enabled())
        autostart_check = ttk.Checkbutton(
            left_pane,
            text="Iniciar automaticamente com o Windows",
            variable=self.autostart_var,
            command=self.toggle_autostart
        )
        autostart_check.pack(anchor="w", pady=(4, 0))

        # --- Right Pane: Embedded QR Code ---
        self.qr_label = ttk.Label(right_pane)
        self.qr_label.pack(pady=6)

        self.qr_info = ttk.Label(right_pane, text="", justify=tk.CENTER, style="Subtitle.TLabel")
        self.qr_info.pack(pady=(0, 6))

        self._update_qr_preview()

    def _populate_adapters(self):
        """Loads available interfaces into the combo box"""
        interfaces = get_network_interfaces()
        combo_values = []
        default_index = 0

        for idx, iface in enumerate(interfaces):
            tag = " [Recomendado]" if iface["is_recommended"] else ""
            label = f"{iface['type']}: {iface['ip']} ({iface['name']}){tag}"
            combo_values.append(label)
            if iface["ip"] == self.selected_ip:
                default_index = idx

        self.adapter_interfaces = interfaces
        self.adapter_combo["values"] = combo_values
        if combo_values:
            self.adapter_combo.current(default_index)

    def _on_adapter_selected(self, event):
        idx = self.adapter_combo.current()
        if 0 <= idx < len(self.adapter_interfaces):
            self.selected_ip = self.adapter_interfaces[idx]["ip"]
            self._update_qr_preview()

    def _update_qr_preview(self):
        """Renders QR code directly in the Tkinter label"""
        try:
            port = int(self.port_entry.get().strip() or "5000")
        except ValueError:
            port = 5000

        img = self.server.generate_qr_image(self.selected_ip)
        if img:
            # Resize cleanly for UI
            img = img.resize((210, 210), Image.Resampling.NEAREST)
            self.qr_photo = ImageTk.PhotoImage(img)
            self.qr_label.config(image=self.qr_photo)
            self.qr_info.config(text=f"Aponte a câmara da app Ratphone\nIP: {self.selected_ip}  Porta: {port}\n(abre a app diretamente)")
        else:
            self.qr_label.config(text="QR Code Indisponível\nInstale Pillow e qrcode")
            self.qr_info.config(text=f"Conecte manualmente:\n{self.selected_ip}:{port}")

    def toggle_server(self):
        if not self.running:
            self.start_server()
        else:
            self.stop_server()

    def start_server(self):
        if self.running:
            return

        try:
            port = int(self.port_entry.get().strip() or "5000")
            self.server.port = port
            self.server.discovery_server.tcp_port = port
            self.server.discovery_server.udp_port = port
        except ValueError:
            messagebox.showerror("Erro", "Porta inválida. Use um número inteiro (ex: 5000).")
            return

        self.running = True
        self.btn_toggle.config(text="⏹ Parar Servidor")
        self.status_badge.config(text=" AGUARDANDO CONEXÃO ", style="BadgeBlue.TLabel")
        self.port_entry.config(state="disabled")
        self.adapter_combo.config(state="disabled")

        self.server_thread = threading.Thread(target=self.server.start, daemon=True, name="ServerThread")
        self.server_thread.start()

    def stop_server(self):
        if not self.running:
            return

        self.running = False
        self.server.stop()
        self.btn_toggle.config(text="▶ Iniciar Servidor")
        self.status_badge.config(text=" PARADO ", style="BadgeRed.TLabel")
        self.client_label.config(text="Nenhum")
        self.pps_label.config(text="0 pkt/s")
        self.port_entry.config(state="normal")
        self.adapter_combo.config(state="readonly")

    def _on_client_connect(self, client_ip, client_port):
        self.root.after(0, lambda: self._update_client_ui(f"{client_ip}:{client_port}", True))

    def _on_client_disconnect(self):
        self.root.after(0, lambda: self._update_client_ui("Nenhum", False))

    def _on_metrics_update(self, pps, total):
        self.root.after(0, lambda: self.pps_label.config(text=f"{pps} pkt/s"))

    def _update_client_ui(self, client_str, is_connected):
        self.client_label.config(text=client_str)
        if is_connected:
            self.status_badge.config(text=" CONECTADO ", style="BadgeGreen.TLabel")
        elif self.running:
            self.status_badge.config(text=" AGUARDANDO CONEXÃO ", style="BadgeBlue.TLabel")
        else:
            self.status_badge.config(text=" PARADO ", style="BadgeRed.TLabel")

    # --- System Tray Integration ---
    def _init_tray(self):
        if not TRAY_AVAILABLE:
            return

        image = create_tray_icon_image()
        menu = pystray.Menu(
            item('Abrir Ratphone', self.restore_from_tray, default=True),
            item('Alternar Servidor', lambda: self.root.after(0, self.toggle_server)),
            pystray.Menu.SEPARATOR,
            item('Sair', self.quit_application)
        )
        self.tray_icon = pystray.Icon("Ratphone", image, "Ratphone Air Mouse", menu)
        self.tray_icon.run_detached()

    def minimize_to_tray(self):
        """Hides the GUI window to the system tray"""
        if TRAY_AVAILABLE and self.tray_icon:
            self.root.withdraw()
            try:
                self.tray_icon.notify("Ratphone continua em execução em segundo plano.", "Ratphone Air Mouse")
            except Exception:
                pass
        else:
            self.root.iconify()

    def restore_from_tray(self, icon=None, item=None):
        """Restores the GUI from tray"""
        self.root.after(0, self._show_window)

    def _show_window(self):
        self.root.deiconify()
        self.root.lift()
        self.root.focus_force()

    def on_close_window(self):
        """Intercepts window 'X' button to minimize instead of exiting"""
        if TRAY_AVAILABLE and self.tray_icon:
            self.minimize_to_tray()
        else:
            self.quit_application()

    def quit_application(self, icon=None, item=None):
        """Clean shutdown of tray, server, and GUI"""
        self.stop_server()
        if self.tray_icon:
            try:
                self.tray_icon.stop()
            except Exception:
                pass
        self.root.after(0, self.root.destroy)

    # --- Auto-Start on Boot ---
    def _check_autostart_enabled(self):
        try:
            key = winreg.OpenKey(
                winreg.HKEY_CURRENT_USER,
                r"Software\Microsoft\Windows\CurrentVersion\Run",
                0,
                winreg.KEY_READ
            )
            val, _ = winreg.QueryValueEx(key, "RatphoneServer")
            winreg.CloseKey(key)
            return bool(val)
        except Exception:
            return False

    def toggle_autostart(self):
        try:
            key = winreg.OpenKey(
                winreg.HKEY_CURRENT_USER,
                r"Software\Microsoft\Windows\CurrentVersion\Run",
                0,
                winreg.KEY_SET_VALUE
            )
            if self.autostart_var.get():
                target = sys.executable
                if not getattr(sys, 'frozen', False):
                    # In python script mode, run gui.py
                    target = f'"{sys.executable}" "{os.path.abspath(__file__)}"'
                winreg.SetValueEx(key, "RatphoneServer", 0, winreg.REG_SZ, target)
            else:
                try:
                    winreg.DeleteValue(key, "RatphoneServer")
                except FileNotFoundError:
                    pass
            winreg.CloseKey(key)
        except Exception as e:
            messagebox.showwarning("Aviso", f"Não foi possível atualizar o arranque automático: {e}")

    def run(self):
        self.root.mainloop()


if __name__ == "__main__":
    app = RatphoneGUI()
    app.run()
