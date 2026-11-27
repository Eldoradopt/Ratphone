#!/usr/bin/env python3
"""
Ratphone - Laser Overlay Manager (v3.0 Per-Pixel Alpha Engine)
Provides a smooth, anti-aliased, click-through layered window overlay using
Win32 UpdateLayeredWindow + Pillow RGBA Gaussian glow across all monitors.
"""

import threading
import queue
import ctypes
from ctypes import wintypes

try:
    import win32api
    import win32con
    import win32gui
    from PIL import Image, ImageDraw, ImageFilter
    LASER_AVAILABLE = True
except ImportError:
    LASER_AVAILABLE = False


# Win32 constants & structures for UpdateLayeredWindow
WS_EX_LAYERED = 0x00080000
WS_EX_TRANSPARENT = 0x00000020
WS_EX_TOPMOST = 0x00000008
WS_EX_TOOLWINDOW = 0x00000080
WS_EX_NOACTIVATE = 0x08000000
WS_POPUP = 0x80000000

ULW_ALPHA = 0x00000002
AC_SRC_OVER = 0x00
AC_SRC_ALPHA = 0x01
DIB_RGB_COLORS = 0
SW_HIDE = 0
SW_SHOWNA = 8
HWND_TOPMOST = -1
SWP_NOMOVE = 0x0002
SWP_NOSIZE = 0x0001
SWP_NOACTIVATE = 0x0010
SWP_SHOWWINDOW = 0x0040


class POINT(ctypes.Structure):
    _fields_ = [("x", ctypes.c_long), ("y", ctypes.c_long)]


class SIZE(ctypes.Structure):
    _fields_ = [("cx", ctypes.c_long), ("cy", ctypes.c_long)]


class BLENDFUNCTION(ctypes.Structure):
    _fields_ = [
        ("BlendOp", ctypes.c_byte),
        ("BlendFlags", ctypes.c_byte),
        ("SourceConstantAlpha", ctypes.c_byte),
        ("AlphaFormat", ctypes.c_byte),
    ]


class BITMAPINFOHEADER(ctypes.Structure):
    _fields_ = [
        ("biSize", wintypes.DWORD),
        ("biWidth", ctypes.c_long),
        ("biHeight", ctypes.c_long),
        ("biPlanes", wintypes.WORD),
        ("biBitCount", wintypes.WORD),
        ("biCompression", wintypes.DWORD),
        ("biSizeImage", wintypes.DWORD),
        ("biXPelsPerMeter", ctypes.c_long),
        ("biYPelsPerMeter", ctypes.c_long),
        ("biClrUsed", wintypes.DWORD),
        ("biClrImportant", wintypes.DWORD),
    ]


def _hex_to_rgb(hex_color):
    """Parses #RRGGBB into (r, g, b), falling back to bright red."""
    try:
        h = hex_color.lstrip("#")
        if len(h) == 6:
            return int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16)
    except Exception:
        pass
    return 255, 40, 40


def _render_laser_rgba(style, color_hex, size):
    """
    Renders an anti-aliased, soft-glow RGBA PIL Image for the requested laser style.
    Uses 2x supersampling for crisp edges and GaussianBlur for smooth radial glow.
    """
    r, g, b = _hex_to_rgb(color_hex)
    base_size = max(10, min(int(size), 40))

    if style == "spotlight":
        canvas_px = max(160, base_size * 8)
    elif style == "neon_ring":
        canvas_px = max(128, base_size * 6)
    else:  # dot
        canvas_px = max(96, base_size * 5)

    # Ensure even dimension
    if canvas_px % 2 != 0:
        canvas_px += 1

    scale = 2
    hi_px = canvas_px * scale
    cx = hi_px // 2
    cy = hi_px // 2

    glow_layer = Image.new("RGBA", (hi_px, hi_px), (0, 0, 0, 0))
    glow_draw = ImageDraw.Draw(glow_layer)

    core_layer = Image.new("RGBA", (hi_px, hi_px), (0, 0, 0, 0))
    core_draw = ImageDraw.Draw(core_layer)

    if style == "spotlight":
        r_ring = max(34, base_size * 2.4) * scale
        # Soft tinted aura inside spotlight
        glow_draw.ellipse(
            [cx - r_ring, cy - r_ring, cx + r_ring, cy + r_ring],
            fill=(r, g, b, 34),
            outline=(r, g, b, 210),
            width=4 * scale,
        )
        glow_layer = glow_layer.filter(ImageFilter.GaussianBlur(radius=5 * scale))

        # Crisp outer ring + precision center dot
        core_draw.ellipse(
            [cx - r_ring, cy - r_ring, cx + r_ring, cy + r_ring],
            outline=(r, g, b, 230),
            width=2 * scale,
        )
        dot_r = 4 * scale
        core_draw.ellipse(
            [cx - dot_r, cy - dot_r, cx + dot_r, cy + dot_r],
            fill=(r, g, b, 255),
            outline=(255, 255, 255, 230),
            width=1 * scale,
        )

    elif style == "neon_ring":
        r_ring = max(20, base_size * 1.7) * scale
        glow_draw.ellipse(
            [cx - r_ring, cy - r_ring, cx + r_ring, cy + r_ring],
            outline=(r, g, b, 235),
            width=5 * scale,
        )
        glow_layer = glow_layer.filter(ImageFilter.GaussianBlur(radius=6 * scale))

        core_draw.ellipse(
            [cx - r_ring, cy - r_ring, cx + r_ring, cy + r_ring],
            outline=(r, g, b, 255),
            width=2.5 * scale,
        )
        inner_r = r_ring - 3 * scale
        core_draw.ellipse(
            [cx - inner_r, cy - inner_r, cx + inner_r, cy + inner_r],
            outline=(255, 255, 255, 210),
            width=1 * scale,
        )
        dot_r = 3 * scale
        core_draw.ellipse(
            [cx - dot_r, cy - dot_r, cx + dot_r, cy + dot_r],
            fill=(255, 255, 255, 240),
        )

    else:
        # Clean, smooth anti-aliased glowing laser dot
        dot_r = max(5, base_size * 0.48) * scale
        halo_r = dot_r * 2.2
        glow_draw.ellipse(
            [cx - halo_r, cy - halo_r, cx + halo_r, cy + halo_r],
            fill=(r, g, b, 150),
        )
        glow_layer = glow_layer.filter(ImageFilter.GaussianBlur(radius=dot_r * 0.85))

        # Smooth saturated dot with subtle bright center
        core_draw.ellipse(
            [cx - dot_r, cy - dot_r, cx + dot_r, cy + dot_r],
            fill=(r, g, b, 250),
        )
        inner_r = max(2 * scale, dot_r * 0.42)
        core_draw.ellipse(
            [cx - inner_r, cy - inner_r, cx + inner_r, cy + inner_r],
            fill=(255, 255, 255, 235),
        )

    combined = Image.alpha_composite(glow_layer, core_layer)
    return combined.resize((canvas_px, canvas_px), Image.Resampling.LANCZOS)


class LaserManager:
    """Thread-safe Laser Pointer overlay manager with per-pixel alpha & multi-monitor support."""

    def __init__(self):
        self.enabled = False
        self.color = "#FF0000"
        self.style = "dot"  # dot, spotlight, neon_ring
        self.size = 14
        self._cmd_queue = queue.Queue()
        self._overlay_thread = None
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
        try:
            ctypes.windll.shcore.SetProcessDpiAwareness(2)
        except Exception:
            try:
                ctypes.windll.user32.SetProcessDPIAware()
            except Exception:
                pass

        user32 = ctypes.windll.user32
        gdi32 = ctypes.windll.gdi32

        # Register minimal Win32 window class for layered overlay
        wc = win32gui.WNDCLASS()
        wc.lpfnWndProc = win32gui.DefWindowProc
        wc.lpszClassName = "RatphoneLaserOverlayClass"
        wc.hInstance = win32api.GetModuleHandle(None)
        try:
            class_atom = win32gui.RegisterClass(wc)
        except Exception:
            class_atom = wc.lpszClassName

        ex_style = (
            WS_EX_LAYERED
            | WS_EX_TRANSPARENT
            | WS_EX_TOPMOST
            | WS_EX_TOOLWINDOW
            | WS_EX_NOACTIVATE
        )
        hwnd = win32gui.CreateWindowEx(
            ex_style,
            class_atom,
            "RatphoneLaserOverlay",
            WS_POPUP,
            0,
            0,
            100,
            100,
            0,
            0,
            wc.hInstance,
            None,
        )

        hbmp = None
        mem_dc = None
        img_w = 0
        img_h = 0

        def rebuild_bitmap():
            nonlocal hbmp, mem_dc, img_w, img_h
            if hbmp:
                gdi32.DeleteObject(hbmp)
                hbmp = None
            if mem_dc:
                gdi32.DeleteDC(mem_dc)
                mem_dc = None

            img = _render_laser_rgba(self.style, self.color, self.size)
            img_w, img_h = img.size

            # Premultiply alpha and convert RGBA -> BGRA bottom-up for Win32 DIB
            r_ch, g_ch, b_ch, a_ch = img.split()
            premult = Image.merge(
                "RGBA",
                (
                    b_ch.point(lambda p: p),
                    g_ch.point(lambda p: p),
                    r_ch.point(lambda p: p),
                    a_ch,
                ),
            )
            # Win32 UpdateLayeredWindow expects premultiplied BGRA
            raw_bytes = bytearray(premult.tobytes("raw", "RGBA"))
            for i in range(0, len(raw_bytes), 4):
                alpha = raw_bytes[i + 3]
                if alpha < 255:
                    raw_bytes[i] = (raw_bytes[i] * alpha) // 255
                    raw_bytes[i + 1] = (raw_bytes[i + 1] * alpha) // 255
                    raw_bytes[i + 2] = (raw_bytes[i + 2] * alpha) // 255

            bmi = BITMAPINFOHEADER()
            bmi.biSize = ctypes.sizeof(BITMAPINFOHEADER)
            bmi.biWidth = img_w
            bmi.biHeight = -img_h  # Top-down DIB
            bmi.biPlanes = 1
            bmi.biBitCount = 32
            bmi.biCompression = DIB_RGB_COLORS

            screen_dc = user32.GetDC(0)
            mem_dc = gdi32.CreateCompatibleDC(screen_dc)
            bits_ptr = ctypes.c_void_p()
            hbmp = gdi32.CreateDIBSection(
                screen_dc,
                ctypes.byref(bmi),
                DIB_RGB_COLORS,
                ctypes.byref(bits_ptr),
                None,
                0,
            )
            user32.ReleaseDC(0, screen_dc)

            if hbmp and bits_ptr.value:
                ctypes.memmove(bits_ptr.value, bytes(raw_bytes), len(raw_bytes))
                gdi32.SelectObject(mem_dc, hbmp)

        def update_position(cx, cy):
            if not mem_dc or not hbmp:
                return
            screen_dc = user32.GetDC(0)
            pt_dst = POINT(cx - img_w // 2, cy - img_h // 2)
            sz = SIZE(img_w, img_h)
            pt_src = POINT(0, 0)
            blend = BLENDFUNCTION(AC_SRC_OVER, 0, 255, AC_SRC_ALPHA)

            user32.UpdateLayeredWindow(
                hwnd,
                screen_dc,
                ctypes.byref(pt_dst),
                ctypes.byref(sz),
                mem_dc,
                ctypes.byref(pt_src),
                0,
                ctypes.byref(blend),
                ULW_ALPHA,
            )
            user32.ReleaseDC(0, screen_dc)

        rebuild_bitmap()
        last_pos = None

        try:
            while True:
                # Drain pending Win32 messages so window stays responsive
                win32gui.PumpWaitingMessages()

                dirty = False
                while not self._cmd_queue.empty():
                    cmd, args = self._cmd_queue.get_nowait()
                    if cmd == "disable":
                        user32.ShowWindow(hwnd, SW_HIDE)
                        last_pos = None
                    elif cmd == "enable":
                        self.color = args[0]
                        if len(args) > 1:
                            self.style = args[1]
                        if len(args) > 2:
                            self.size = args[2]
                        dirty = True
                        user32.ShowWindow(hwnd, SW_SHOWNA)
                        user32.SetWindowPos(
                            hwnd,
                            HWND_TOPMOST,
                            0,
                            0,
                            0,
                            0,
                            SWP_NOMOVE | SWP_NOSIZE | SWP_NOACTIVATE | SWP_SHOWWINDOW,
                        )
                    elif cmd == "config":
                        self.color, self.style, self.size = args
                        dirty = True

                if dirty:
                    rebuild_bitmap()
                    last_pos = None

                if self.enabled:
                    try:
                        pos = win32gui.GetCursorPos()
                        if pos != last_pos:
                            update_position(pos[0], pos[1])
                            last_pos = pos
                    except Exception:
                        pass

                threading.Event().wait(0.014)  # ~70 FPS smooth tracking
        finally:
            if hbmp:
                gdi32.DeleteObject(hbmp)
            if mem_dc:
                gdi32.DeleteDC(mem_dc)
            try:
                win32gui.DestroyWindow(hwnd)
            except Exception:
                pass
