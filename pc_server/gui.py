#!/usr/bin/env python3
"""
Ratphone Air Mouse Server - Modern Desktop GUI (v3.0)
Features:
- Modern Dark Slate UI with card-based layout
- Live Embedded QR Code (dynamic interface selection)
- Automatic & manual network interface refresh on network changes
- Real-time Connection Telemetry (PPS, client IP)
- System Tray minimization & Auto-start on Windows boot
"""

import tkinter as tk
from tkinter import ttk, messagebox
import threading
import sys
import os
import ctypes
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


# Dark Slate Color Palette
BG_DARK = "#0F172A"
CARD_BG = "#1E293B"
CARD_BORDER = "#334155"
INPUT_BG = "#0F172A"
TEXT_PRIMARY = "#F8FAFC"
TEXT_SECONDARY = "#94A3B8"
ACCENT_BLUE = "#3B82F6"
ACCENT_BLUE_HOVER = "#2563EB"
SUCCESS_BG = "#064E3B"
SUCCESS_FG = "#6EE7B7"
WAIT_BG = "#1E3A8A"
WAIT_FG = "#93C5FD"
STOP_BG = "#7F1D1D"
STOP_FG = "#FCA5A5"
DANGER_BTN = "#DC2626"
DANGER_BTN_HOVER = "#B91C1C"
SECONDARY_BTN = "#334155"
SECONDARY_BTN_HOVER = "#475569"


def _resource_path(filename):
    """Resolves bundled resource path in both script and PyInstaller modes."""
    base = getattr(sys, "_MEIPASS", os.path.dirname(os.path.abspath(__file__)))
    return os.path.join(base, filename)


def create_tray_icon_image():
    """Loads the Ratphone icon for the system tray, with drawn fallback."""
    ico_path = _resource_path("ratphone.ico")
    if os.path.exists(ico_path):
        try:
            return Image.open(ico_path).convert("RGBA").resize((64, 64), Image.Resampling.LANCZOS)
        except Exception:
            pass
    img = Image.new("RGBA", (64, 64), color=(0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([12, 8, 52, 56], radius=16, fill="#3B82F6")
    d.line([32, 10, 32, 28], fill="#FFFFFF", width=2)
    d.rounded_rectangle([29, 16, 35, 26], radius=3, fill="#F59E0B")
    return img


class RatphoneGUI:
    def __init__(self):
        self.root = tk.Tk()
        self.root.title("Ratphone Air Mouse Server")
        self.root.geometry("690x560")
        self.root.minsize(650, 520)
        self.root.configure(bg=BG_DARK)
        try:
            ico_path = _resource_path("ratphone.ico")
            if os.path.exists(ico_path):
                self.root.iconbitmap(ico_path)
        except Exception:
            pass

        self.server = AirMouseServer()
        self.server_thread = None
        self.running = False

        self.tray_icon = None
        self.qr_photo = None
        self.adapter_interfaces = []
        self._last_iface_signature = None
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

        # Start automatic network change polling (every 3 seconds)
        self.root.after(3000, self._poll_network_changes)

    def _setup_styles(self):
        self.style = ttk.Style()
        self.style.theme_use("clam")

        # Configure dark ttk Combobox & Checkbutton
        self.style.configure(
            "Dark.TCombobox",
            fieldbackground=INPUT_BG,
            background=SECONDARY_BTN,
            foreground=TEXT_PRIMARY,
            arrowcolor=TEXT_PRIMARY,
            bordercolor=CARD_BORDER,
            lightcolor=CARD_BORDER,
            darkcolor=CARD_BORDER,
            padding=6,
        )
        self.style.map(
            "Dark.TCombobox",
            fieldbackground=[("readonly", INPUT_BG)],
            selectbackground=[("readonly", ACCENT_BLUE)],
            selectforeground=[("readonly", TEXT_PRIMARY)],
        )
        self.root.option_add("*TCombobox*Listbox.background", CARD_BG)
        self.root.option_add("*TCombobox*Listbox.foreground", TEXT_PRIMARY)
        self.root.option_add("*TCombobox*Listbox.selectBackground", ACCENT_BLUE)
        self.root.option_add("*TCombobox*Listbox.selectForeground", TEXT_PRIMARY)

        self.style.configure(
            "Dark.TCheckbutton",
            background=BG_DARK,
            foreground=TEXT_SECONDARY,
            font=("Segoe UI", 9),
        )
        self.style.map(
            "Dark.TCheckbutton",
            background=[("active", BG_DARK)],
            foreground=[("active", TEXT_PRIMARY)],
        )

    def _make_card(self, parent, title=None):
        """Creates a styled dark card frame with subtle 1px border."""
        outer = tk.Frame(parent, bg=CARD_BORDER, padx=1, pady=1)
        inner = tk.Frame(outer, bg=CARD_BG, padx=14, pady=12)
        inner.pack(fill=tk.BOTH, expand=True)
        if title:
            tk.Label(
                inner,
                text=title,
                font=("Segoe UI", 10, "bold"),
                bg=CARD_BG,
                fg=TEXT_PRIMARY,
                anchor="w",
            ).pack(fill=tk.X, pady=(0, 8))
        return outer, inner

    def _setup_ui(self):
        container = tk.Frame(self.root, bg=BG_DARK, padx=20, pady=18)
        container.pack(fill=tk.BOTH, expand=True)

        # Header section
        header_frame = tk.Frame(container, bg=BG_DARK)
        header_frame.pack(fill=tk.X, pady=(0, 16))

        tk.Label(
            header_frame,
            text="Ratphone Air Mouse",
            font=("Segoe UI", 18, "bold"),
            bg=BG_DARK,
            fg=TEXT_PRIMARY,
        ).pack(anchor="w")

        tk.Label(
            header_frame,
            text="Servidor PC para controlo remoto de rato, macros e apresentações",
            font=("Segoe UI", 9),
            bg=BG_DARK,
            fg=TEXT_SECONDARY,
        ).pack(anchor="w", pady=(2, 0))

        # Main 2-column content
        content_frame = tk.Frame(container, bg=BG_DARK)
        content_frame.pack(fill=tk.BOTH, expand=True)

        left_pane = tk.Frame(content_frame, bg=BG_DARK)
        left_pane.pack(side=tk.LEFT, fill=tk.BOTH, expand=True, padx=(0, 14))

        right_outer, right_pane = self._make_card(content_frame, "QR Code de Conexão")
        right_outer.pack(side=tk.RIGHT, fill=tk.Y)

        # --- Left Pane: Status Card ---
        status_outer, status_card = self._make_card(left_pane, "Estado do Servidor")
        status_outer.pack(fill=tk.X, pady=(0, 12))

        row1 = tk.Frame(status_card, bg=CARD_BG)
        row1.pack(fill=tk.X, pady=3)
        tk.Label(row1, text="Estado", font=("Segoe UI", 9), bg=CARD_BG, fg=TEXT_SECONDARY).pack(side=tk.LEFT)
        self.status_badge = tk.Label(
            row1,
            text="  PARADO  ",
            font=("Segoe UI", 8, "bold"),
            bg=STOP_BG,
            fg=STOP_FG,
            padx=8,
            pady=3,
        )
        self.status_badge.pack(side=tk.RIGHT)

        row2 = tk.Frame(status_card, bg=CARD_BG)
        row2.pack(fill=tk.X, pady=3)
        tk.Label(row2, text="Cliente Ativo", font=("Segoe UI", 9), bg=CARD_BG, fg=TEXT_SECONDARY).pack(side=tk.LEFT)
        self.client_label = tk.Label(
            row2, text="Nenhum", font=("Segoe UI", 9, "bold"), bg=CARD_BG, fg=TEXT_PRIMARY
        )
        self.client_label.pack(side=tk.RIGHT)

        row3 = tk.Frame(status_card, bg=CARD_BG)
        row3.pack(fill=tk.X, pady=3)
        tk.Label(row3, text="Tráfego (PPS)", font=("Segoe UI", 9), bg=CARD_BG, fg=TEXT_SECONDARY).pack(side=tk.LEFT)
        self.pps_label = tk.Label(
            row3, text="0 pkt/s", font=("Segoe UI", 9, "bold"), bg=CARD_BG, fg=TEXT_PRIMARY
        )
        self.pps_label.pack(side=tk.RIGHT)

        # --- Left Pane: Network Card ---
        net_outer, net_card = self._make_card(left_pane, "Configuração de Rede")
        net_outer.pack(fill=tk.X, pady=(0, 12))

        tk.Label(
            net_card, text="Interface de Rede (atualiza automaticamente)", font=("Segoe UI", 9), bg=CARD_BG, fg=TEXT_SECONDARY
        ).pack(anchor="w", pady=(0, 5))

        iface_row = tk.Frame(net_card, bg=CARD_BG)
        iface_row.pack(fill=tk.X, pady=(0, 10))

        self.adapter_combo = ttk.Combobox(iface_row, state="readonly", style="Dark.TCombobox")
        self.adapter_combo.pack(side=tk.LEFT, fill=tk.X, expand=True, padx=(0, 6))
        self.adapter_combo.bind("<<ComboboxSelected>>", self._on_adapter_selected)

        self.btn_refresh_net = tk.Button(
            iface_row,
            text="↻",
            font=("Segoe UI", 11, "bold"),
            bg=SECONDARY_BTN,
            fg=TEXT_PRIMARY,
            activebackground=SECONDARY_BTN_HOVER,
            activeforeground=TEXT_PRIMARY,
            relief=tk.FLAT,
            bd=0,
            width=3,
            cursor="hand2",
            command=self.refresh_network_interfaces,
        )
        self.btn_refresh_net.pack(side=tk.RIGHT)

        self._populate_adapters()

        port_frame = tk.Frame(net_card, bg=CARD_BG)
        port_frame.pack(fill=tk.X)
        tk.Label(port_frame, text="Porta TCP / UDP", font=("Segoe UI", 9), bg=CARD_BG, fg=TEXT_SECONDARY).pack(
            side=tk.LEFT
        )
        self.port_entry = tk.Entry(
            port_frame,
            width=8,
            font=("Segoe UI", 10, "bold"),
            bg=INPUT_BG,
            fg=TEXT_PRIMARY,
            insertbackground=TEXT_PRIMARY,
            relief=tk.FLAT,
            highlightthickness=1,
            highlightbackground=CARD_BORDER,
            highlightcolor=ACCENT_BLUE,
            justify=tk.CENTER,
        )
        self.port_entry.insert(0, str(self.server.port))
        self.port_entry.pack(side=tk.RIGHT, ipady=3)
        self.port_entry.bind("<FocusOut>", lambda e: self._update_qr_preview())

        # --- Left Pane: Action Buttons ---
        btn_frame = tk.Frame(left_pane, bg=BG_DARK)
        btn_frame.pack(fill=tk.X, pady=(0, 10))

        self.btn_toggle = tk.Button(
            btn_frame,
            text="▶  Iniciar Servidor",
            font=("Segoe UI", 10, "bold"),
            bg=ACCENT_BLUE,
            fg=TEXT_PRIMARY,
            activebackground=ACCENT_BLUE_HOVER,
            activeforeground=TEXT_PRIMARY,
            relief=tk.FLAT,
            bd=0,
            pady=9,
            cursor="hand2",
            command=self.toggle_server,
        )
        self.btn_toggle.pack(fill=tk.X, pady=(0, 8))

        self.btn_minimize = tk.Button(
            btn_frame,
            text="Minimizar para Bandeja",
            font=("Segoe UI", 9, "bold"),
            bg=SECONDARY_BTN,
            fg=TEXT_PRIMARY,
            activebackground=SECONDARY_BTN_HOVER,
            activeforeground=TEXT_PRIMARY,
            relief=tk.FLAT,
            bd=0,
            pady=7,
            cursor="hand2",
            command=self.minimize_to_tray,
        )
        self.btn_minimize.pack(fill=tk.X)

        # Autostart checkbox
        self.autostart_var = tk.BooleanVar(value=self._check_autostart_enabled())
        autostart_check = ttk.Checkbutton(
            left_pane,
            text="Iniciar automaticamente com o Windows",
            variable=self.autostart_var,
            style="Dark.TCheckbutton",
            command=self.toggle_autostart,
        )
        autostart_check.pack(anchor="w", pady=(2, 0))

        # --- Right Pane: Embedded QR Code ---
        qr_box = tk.Frame(right_pane, bg="#FFFFFF", padx=10, pady=10)
        qr_box.pack(pady=(4, 12))

        self.qr_label = tk.Label(qr_box, bg="#FFFFFF")
        self.qr_label.pack()

        self.qr_ip_label = tk.Label(
            right_pane,
            text="",
            font=("Segoe UI", 11, "bold"),
            bg=CARD_BG,
            fg=TEXT_PRIMARY,
            justify=tk.CENTER,
        )
        self.qr_ip_label.pack(pady=(0, 4))

        self.qr_info = tk.Label(
            right_pane,
            text="",
            font=("Segoe UI", 8),
            bg=CARD_BG,
            fg=TEXT_SECONDARY,
            justify=tk.CENTER,
        )
        self.qr_info.pack(pady=(0, 4))

        self._update_qr_preview()

    def _populate_adapters(self):
        """Loads available interfaces into the combo box and updates selected_ip if needed."""
        interfaces = get_network_interfaces()
        signature = tuple((i["name"], i["ip"], i["type"]) for i in interfaces)
        self._last_iface_signature = signature
        self.adapter_interfaces = interfaces

        combo_values = []
        available_ips = [i["ip"] for i in interfaces]

        # If current IP disappeared (e.g. Wi-Fi switched) or was loopback, switch to best interface
        if interfaces and (
            self.selected_ip not in available_ips or self.selected_ip.startswith("127.")
        ):
            self.selected_ip = interfaces[0]["ip"]

        default_index = 0
        for idx, iface in enumerate(interfaces):
            tag = " ★" if iface["is_recommended"] else ""
            label = f"{iface['type']}: {iface['ip']} ({iface['name']}){tag}"
            combo_values.append(label)
            if iface["ip"] == self.selected_ip:
                default_index = idx

        self.adapter_combo["values"] = combo_values
        if combo_values:
            self.adapter_combo.current(default_index)

    def refresh_network_interfaces(self):
        """Manual or automatic refresh of network interfaces and QR code."""
        old_ip = self.selected_ip
        interfaces = get_network_interfaces()
        signature = tuple((i["name"], i["ip"], i["type"]) for i in interfaces)

        if signature != self._last_iface_signature:
            self._populate_adapters()
            self._update_qr_preview()
        elif old_ip != self.selected_ip:
            self._update_qr_preview()

    def _poll_network_changes(self):
        """Polls every 3s for network/IP changes so users never need to restart the app."""
        try:
            self.refresh_network_interfaces()
        except Exception:
            pass
        self.root.after(3000, self._poll_network_changes)

    def _on_adapter_selected(self, event):
        idx = self.adapter_combo.current()
        if 0 <= idx < len(self.adapter_interfaces):
            self.selected_ip = self.adapter_interfaces[idx]["ip"]
            self._update_qr_preview()

    def _update_qr_preview(self):
        """Renders QR code directly in the Tkinter label."""
        try:
            port = int(self.port_entry.get().strip() or "5000")
        except ValueError:
            port = 5000

        self.server.port = port
        img = self.server.generate_qr_image(self.selected_ip)
        if img:
            img = img.resize((200, 200), Image.Resampling.NEAREST)
            self.qr_photo = ImageTk.PhotoImage(img)
            self.qr_label.config(image=self.qr_photo, text="")
            self.qr_ip_label.config(text=f"{self.selected_ip}:{port}")
            self.qr_info.config(text="Leia o QR Code na app Ratphone\npara preencher o IP automaticamente")
        else:
            self.qr_label.config(text="QR Indisponível\nInstale Pillow e qrcode", image="")
            self.qr_ip_label.config(text=f"{self.selected_ip}:{port}")
            self.qr_info.config(text="Conecte manualmente na app")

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
        self.btn_toggle.config(
            text="⏹  Parar Servidor",
            bg=DANGER_BTN,
            activebackground=DANGER_BTN_HOVER,
        )
        self.status_badge.config(text="  AGUARDANDO  ", bg=WAIT_BG, fg=WAIT_FG)
        self.port_entry.config(state="disabled")
        self._update_qr_preview()

        self.server_thread = threading.Thread(target=self.server.start, daemon=True, name="ServerThread")
        self.server_thread.start()

    def stop_server(self):
        if not self.running:
            return

        self.running = False
        self.server.stop()
        self.btn_toggle.config(
            text="▶  Iniciar Servidor",
            bg=ACCENT_BLUE,
            activebackground=ACCENT_BLUE_HOVER,
        )
        self.status_badge.config(text="  PARADO  ", bg=STOP_BG, fg=STOP_FG)
        self.client_label.config(text="Nenhum")
        self.pps_label.config(text="0 pkt/s")
        self.port_entry.config(state="normal")

    def _on_client_connect(self, client_ip, client_port):
        self.root.after(0, lambda: self._update_client_ui(f"{client_ip}:{client_port}", True))

    def _on_client_disconnect(self):
        self.root.after(0, lambda: self._update_client_ui("Nenhum", False))

    def _on_metrics_update(self, pps, total):
        self.root.after(0, lambda: self.pps_label.config(text=f"{pps} pkt/s"))

    def _update_client_ui(self, client_str, is_connected):
        self.client_label.config(text=client_str)
        if is_connected:
            self.status_badge.config(text="  CONECTADO  ", bg=SUCCESS_BG, fg=SUCCESS_FG)
        elif self.running:
            self.status_badge.config(text="  AGUARDANDO  ", bg=WAIT_BG, fg=WAIT_FG)
        else:
            self.status_badge.config(text="  PARADO  ", bg=STOP_BG, fg=STOP_FG)

    # --- System Tray Integration ---
    def _init_tray(self):
        if not TRAY_AVAILABLE:
            return

        image = create_tray_icon_image()
        menu = pystray.Menu(
            item("Abrir Ratphone", self.restore_from_tray, default=True),
            item("Alternar Servidor", lambda: self.root.after(0, self.toggle_server)),
            pystray.Menu.SEPARATOR,
            item("Sair", self.quit_application),
        )
        self.tray_icon = pystray.Icon("Ratphone", image, "Ratphone Air Mouse", menu)
        self.tray_icon.run_detached()

    def minimize_to_tray(self):
        """Hides the GUI window to the system tray."""
        if TRAY_AVAILABLE and self.tray_icon:
            self.root.withdraw()
            try:
                self.tray_icon.notify("Ratphone continua em execução em segundo plano.", "Ratphone Air Mouse")
            except Exception:
                pass
        else:
            self.root.iconify()

    def restore_from_tray(self, icon=None, item=None):
        """Restores the GUI from tray."""
        self.root.after(0, self._show_window)

    def _show_window(self):
        self.root.deiconify()
        self.root.lift()
        self.root.focus_force()

    def on_close_window(self):
        """Intercepts window 'X' button to minimize instead of exiting."""
        if TRAY_AVAILABLE and self.tray_icon:
            self.minimize_to_tray()
        else:
            self.quit_application()

    def quit_application(self, icon=None, item=None):
        """Clean shutdown of tray, server, and GUI."""
        self.stop_server()
        if self.tray_icon:
            try:
                self.tray_icon.visible = False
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
                winreg.KEY_READ,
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
                winreg.KEY_SET_VALUE,
            )
            if self.autostart_var.get():
                target = sys.executable
                if not getattr(sys, "frozen", False):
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


def _acquire_single_instance_lock():
    """Ensures only one Ratphone Server runs at a time; brings existing window to front if already running."""
    kernel32 = ctypes.windll.kernel32
    user32 = ctypes.windll.user32
    mutex = kernel32.CreateMutexW(None, False, "Local\\RatphoneAirMouseServerMutex")
    if kernel32.GetLastError() == 183:  # ERROR_ALREADY_EXISTS
        hwnd = user32.FindWindowW(None, "Ratphone Air Mouse Server")
        if hwnd:
            user32.ShowWindow(hwnd, 9)  # SW_RESTORE
            user32.SetForegroundWindow(hwnd)
        return None
    return mutex


if __name__ == "__main__":
    _instance_mutex = _acquire_single_instance_lock()
    if _instance_mutex is None:
        sys.exit(0)
    app = RatphoneGUI()
    app.run()
