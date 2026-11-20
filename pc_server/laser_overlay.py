#!/usr/bin/env python3
"""
Ratphone - Laser Overlay Manager (v2.1 Robust Engine)
Provides a seamless, DPI-aware, transparent fullscreen overlay across all monitors.
Draws customizable presentation laser pointers (dot, spotlight, neon_ring).
"""

import threading
import queue
import ctypes

try:
    import tkinter as tk
    import win32api
    import win32gui
    import win32con
    LASER_AVAILABLE = True
except ImportError:
    LASER_AVAILABLE = False


class LaserManager:
    """Thread-safe Laser Pointer overlay manager com DPI e multi-monitor support"""
    def __init__(self):
        self.enabled = False
        self.color = "#FF0000"
        self.style = "dot"          # dot, spotlight, neon_ring
        self.size = 14
        self._cmd_queue = queue.Queue()
        self._overlay_thread = None
        self._root = None
        self._canvas = None
        self.cursor_hidden = False

    def enable(self, color="#FF0000", length=100, style="dot", size=14):
        if not LASER_AVAILABLE:
            return
        self.color = color
        self.style = style
        self.size = size
        self.enabled = True
        self._start_thread_if_needed()
        self._cmd_queue.put(("enable", (color, style, size)))

    def disable(self):
        self.enabled = False
        self._cmd_queue.put(("disable", ()))

    def update(self, length, angle):
        pass

    def set_config(self, color=None, style=None, size=None):
        if color:
            self.color = color
        if style:
            self.style = style
        if size:
            self.size = size
        if self.enabled:
            self._cmd_queue.put(("config", (self.color, self.style, self.size)))

    def set_color(self, color):
        self.set_config(color=color)

    def _start_thread_if_needed(self):
        if self._overlay_thread is None or not self._overlay_thread.is_alive():
            self._overlay_thread = threading.Thread(
                target=self._run_loop, daemon=True, name="LaserOverlay"
            )
            self._overlay_thread.start()

    def _run_loop(self):
        # 1. Ativar DPI awareness para alinhamento 1:1 exato com o cursor físico
        try:
            ctypes.windll.shcore.SetProcessDpiAwareness(2) # Per-Monitor DPI Aware
        except Exception:
            try:
                ctypes.windll.user32.SetProcessDPIAware()
            except Exception:
                pass

        try:
            self._root = tk.Tk()
            
            # Cor mágica de transparência (cinza quase branco não conflituoso com DWM)
            TRANS_COLOR = "#010101"
            
            self._root.attributes('-topmost', True)
            self._root.overrideredirect(True)
            self._root.attributes('-transparentcolor', TRANS_COLOR)

            # Obter limites do Virtual Desktop completo (todos os monitores juntos)
            user32 = ctypes.windll.user32
            SM_XVIRTUALSCREEN = 76
            SM_YVIRTUALSCREEN = 77
            SM_CXVIRTUALSCREEN = 78
            SM_CYVIRTUALSCREEN = 79

            vx = user32.GetSystemMetrics(SM_XVIRTUALSCREEN)
            vy = user32.GetSystemMetrics(SM_YVIRTUALSCREEN)
            vw = user32.GetSystemMetrics(SM_CXVIRTUALSCREEN)
            vh = user32.GetSystemMetrics(SM_CYVIRTUALSCREEN)

            self.vx = vx
            self.vy = vy

            self._root.geometry(f"{vw}x{vh}+{vx}+{vy}")

            self._canvas = tk.Canvas(
                self._root,
                width=vw,
                height=vh,
                bg=TRANS_COLOR,
                highlightthickness=0
            )
            self._canvas.pack(fill=tk.BOTH, expand=True)

            # Tornar janela transparente a cliques (click-through)
            try:
                hwnd = int(self._root.frame(), 16)
                GWL_EXSTYLE = -20
                WS_EX_TRANSPARENT = 0x00000020
                WS_EX_NOACTIVATE  = 0x08000000
                style = user32.GetWindowLongW(hwnd, GWL_EXSTYLE)
                user32.SetWindowLongW(hwnd, GWL_EXSTYLE, style | WS_EX_TRANSPARENT | WS_EX_NOACTIVATE)
            except Exception:
                pass

            # Inicia escondido
            self._root.withdraw()

            def poll():
                try:
                    while not self._cmd_queue.empty():
                        cmd, args = self._cmd_queue.get_nowait()
                        if cmd == "disable":
                            self._root.withdraw()
                        elif cmd == "enable":
                            self.color = args[0]
                            if len(args) > 1: self.style = args[1]
                            if len(args) > 2: self.size = args[2]
                            self._root.deiconify()
                            self._root.lift()
                            self._root.attributes('-topmost', True)
                        elif cmd == "config":
                            self.color, self.style, self.size = args
                        elif cmd == "color":
                            self.color = args[0]
                except Exception:
                    pass

                if self.enabled:
                    self._redraw()

                if self._root:
                    self._root.after(16, poll) # ~60 FPS

            self._root.after(16, poll)
            self._root.mainloop()
        except Exception:
            pass

    def _redraw(self):
        if not self._canvas or not self.enabled:
            return
        try:
            self._canvas.delete("all")

            # Posição absoluta do cursor no ecrã
            pos = win32gui.GetCursorPos()
            # Mapear para coordenadas do Canvas (relativo ao Virtual Screen)
            cx = pos[0] - getattr(self, 'vx', 0)
            cy = pos[1] - getattr(self, 'vy', 0)

            col = self.color if (self.color and self.color.startswith("#")) else "#FF0000"

            if self.style == "spotlight":
                # Holofote circular translúcido
                r_spot = max(38, self.size * 3)
                self._canvas.create_oval(
                    cx - r_spot, cy - r_spot, cx + r_spot, cy + r_spot,
                    fill='', outline=col, width=3
                )
                self._canvas.create_oval(
                    cx - 5, cy - 5, cx + 5, cy + 5,
                    fill=col, outline='white', width=1
                )
            elif self.style == "neon_ring":
                # Anel de Neon duplo
                r_ring = max(20, self.size * 2)
                self._canvas.create_oval(
                    cx - r_ring, cy - r_ring, cx + r_ring, cy + r_ring,
                    fill='', outline=col, width=3
                )
                self._canvas.create_oval(
                    cx - (r_ring - 5), cy - (r_ring - 5), cx + (r_ring - 5), cy + (r_ring - 5),
                    fill='', outline='white', width=1
                )
                self._canvas.create_oval(
                    cx - 4, cy - 4, cx + 4, cy + 4,
                    fill=col, outline='white'
                )
            else:
                # Dot Clássico: Núcleo vermelho vibrante com glow concêntrico
                try:
                    r = int(col[1:3], 16)
                    g = int(col[3:5], 16)
                    b = int(col[5:7], 16)
                    glow_color = f'#{r:02x}{g:02x}{b:02x}'
                except Exception:
                    glow_color = col

                # Anel externo suave
                self._canvas.create_oval(
                    cx - 20, cy - 20, cx + 20, cy + 20,
                    fill='', outline=glow_color, width=1
                )
                # Anel médio
                self._canvas.create_oval(
                    cx - 12, cy - 12, cx + 12, cy + 12,
                    fill='', outline=glow_color, width=2
                )
                # Ponto central brilhante
                self._canvas.create_oval(
                    cx - 7, cy - 7, cx + 7, cy + 7,
                    fill=col, outline=col
                )
                # Destaque de centro branco
                self._canvas.create_oval(
                    cx - 2, cy - 2, cx + 2, cy + 2,
                    fill='white', outline='white'
                )
        except Exception:
            pass
