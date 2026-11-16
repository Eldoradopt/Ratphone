#!/usr/bin/env python3
"""
Ratphone - Laser Overlay Manager
Provides a transparent fullscreen overlay for the presentation laser pointer.
"""

import sys
import math
import threading
import queue

try:
    import tkinter as tk
    import win32api
    import win32gui
    import win32con
    LASER_AVAILABLE = True
except ImportError:
    LASER_AVAILABLE = False


class LaserManager:
    """Thread-safe Laser Pointer overlay manager"""
    def __init__(self):
        self.enabled = False
        self.color = "#FF0000"
        self.length = 100
        self.angle = 0
        self.cursor_hidden = False
        self._cmd_queue = queue.Queue()
        self._overlay_thread = None
        self._root = None
        self._canvas = None

    def enable(self, color="#FF0000", length=100):
        if not LASER_AVAILABLE:
            return
        self.color = color
        self.length = length
        self.enabled = True
        self._start_thread_if_needed()
        self._cmd_queue.put(("enable", (color, length)))

    def disable(self):
        self.enabled = False
        self._cmd_queue.put(("disable", ()))

    def update(self, length, angle):
        self.length = length
        self.angle = angle
        if self.enabled:
            self._cmd_queue.put(("update", (length, angle)))

    def set_color(self, color):
        self.color = color
        if self.enabled:
            self._cmd_queue.put(("color", (color,)))

    def _start_thread_if_needed(self):
        if self._overlay_thread is None or not self._overlay_thread.is_alive():
            self._overlay_thread = threading.Thread(target=self._run_loop, daemon=True, name="LaserOverlay")
            self._overlay_thread.start()

    def _run_loop(self):
        try:
            self._root = tk.Tk()
            self._root.attributes('-alpha', 0.4)
            self._root.attributes('-topmost', True)
            self._root.overrideredirect(True)
            self._root.attributes('-transparentcolor', 'white')

            screen_w = self._root.winfo_screenwidth()
            screen_h = self._root.winfo_screenheight()
            self._root.geometry(f"{screen_w}x{screen_h}+0+0")

            self._canvas = tk.Canvas(self._root, width=screen_w, height=screen_h,
                                     bg='white', highlightthickness=0)
            self._canvas.pack(fill=tk.BOTH, expand=True)
            self._canvas.config(cursor='none')

            # Process queue tick
            def poll_queue():
                try:
                    while not self._cmd_queue.empty():
                        cmd, args = self._cmd_queue.get_nowait()
                        if cmd == "disable":
                            self._root.withdraw()
                            self._show_system_cursor()
                        elif cmd == "enable":
                            self._root.deiconify()
                            self._hide_system_cursor()
                            self._redraw()
                        elif cmd in ("update", "color"):
                            self._redraw()
                except Exception:
                    pass

                if self.enabled:
                    self._redraw()

                if self._root:
                    self._root.after(16, poll_queue)  # ~60 FPS

            self._root.after(16, poll_queue)
            self._root.mainloop()
        except Exception:
            pass
        finally:
            self._show_system_cursor()

    def _redraw(self):
        if not self._canvas or not self.enabled:
            return
        try:
            self._canvas.delete("all")
            # Get current cursor position
            pos = win32gui.GetCursorPos()
            cx, cy = pos[0], pos[1]

            angle_rad = math.radians(self.angle)
            ex = cx + self.length * math.cos(angle_rad)
            ey = cy + self.length * math.sin(angle_rad)

            # Laser line
            self._canvas.create_line(cx, cy, ex, ey, fill=self.color, width=3, arrow=tk.LAST)
            # Dot at cursor
            self._canvas.create_oval(cx - 5, cy - 5, cx + 5, cy + 5, fill=self.color, outline=self.color)
        except Exception:
            pass

    def _hide_system_cursor(self):
        if not LASER_AVAILABLE or self.cursor_hidden:
            return
        try:
            win32api.ShowCursor(False)
            self.cursor_hidden = True
        except Exception:
            pass

    def _show_system_cursor(self):
        if not LASER_AVAILABLE or not self.cursor_hidden:
            return
        try:
            win32api.ShowCursor(True)
            self.cursor_hidden = False
        except Exception:
            pass
