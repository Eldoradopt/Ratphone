#!/usr/bin/env python3
"""
Ratphone - High Performance Input Controller
Uses native Windows SendInput API (ctypes) for ultra-low latency mouse/keyboard events,
with graceful fallback to PyAutoGUI on non-Windows platforms.
"""

import sys
import os
import time

try:
    import pyautogui
    pyautogui.FAILSAFE = False
    pyautogui.PAUSE = 0.0
except ImportError:
    pyautogui = None

IS_WINDOWS = sys.platform == "win32"

if IS_WINDOWS:
    import ctypes
    from ctypes import wintypes

    user32 = ctypes.windll.user32

    # ULONG_PTR definition
    ULONG_PTR = wintypes.WPARAM

    # Input types
    INPUT_MOUSE = 0
    INPUT_KEYBOARD = 1
    INPUT_HARDWARE = 2

    # Mouse flags
    MOUSEEVENTF_MOVE = 0x0001
    MOUSEEVENTF_LEFTDOWN = 0x0002
    MOUSEEVENTF_LEFTUP = 0x0004
    MOUSEEVENTF_RIGHTDOWN = 0x0008
    MOUSEEVENTF_RIGHTUP = 0x0010
    MOUSEEVENTF_MIDDLEDOWN = 0x0020
    MOUSEEVENTF_MIDDLEUP = 0x0040
    MOUSEEVENTF_WHEEL = 0x0800
    MOUSEEVENTF_HWHEEL = 0x1000
    MOUSEEVENTF_VIRTUALDESK = 0x4000
    MOUSEEVENTF_ABSOLUTE = 0x8000

    # Keyboard flags
    KEYEVENTF_EXTENDEDKEY = 0x0001
    KEYEVENTF_KEYUP = 0x0002
    KEYEVENTF_UNICODE = 0x0004
    KEYEVENTF_SCANCODE = 0x0008

    # Virtual Key codes
    VK_LEFT = 0x25
    VK_UP = 0x26
    VK_RIGHT = 0x27
    VK_DOWN = 0x28
    VK_PRIOR = 0x21  # Page Up
    VK_NEXT = 0x22   # Page Down
    VK_ESCAPE = 0x1B
    VK_F5 = 0x74
    VK_B = 0x42
    VK_W = 0x57
    VK_VOLUME_MUTE = 0xAD
    VK_VOLUME_DOWN = 0xAE
    VK_VOLUME_UP = 0xAF
    VK_MEDIA_NEXT_TRACK = 0xB0
    VK_MEDIA_PREV_TRACK = 0xB1
    VK_MEDIA_PLAY_PAUSE = 0xB3

    # C Structures
    class MOUSEINPUT(ctypes.Structure):
        _fields_ = (
            ("dx", wintypes.LONG),
            ("dy", wintypes.LONG),
            ("mouseData", wintypes.DWORD),
            ("dwFlags", wintypes.DWORD),
            ("time", wintypes.DWORD),
            ("dwExtraInfo", ULONG_PTR)
        )

    class KEYBDINPUT(ctypes.Structure):
        _fields_ = (
            ("wVk", wintypes.WORD),
            ("wScan", wintypes.WORD),
            ("dwFlags", wintypes.DWORD),
            ("time", wintypes.DWORD),
            ("dwExtraInfo", ULONG_PTR)
        )

    class HARDWAREINPUT(ctypes.Structure):
        _fields_ = (
            ("uMsg", wintypes.DWORD),
            ("wParamL", wintypes.WORD),
            ("wParamH", wintypes.WORD)
        )

    class _INPUTunion(ctypes.Union):
        _fields_ = (
            ("mi", MOUSEINPUT),
            ("ki", KEYBDINPUT),
            ("hi", HARDWAREINPUT)
        )

    class INPUT(ctypes.Structure):
        _anonymous_ = ("_input",)
        _fields_ = (
            ("type", wintypes.DWORD),
            ("_input", _INPUTunion)
        )

    # System metrics constants
    SM_XVIRTUALSCREEN = 76
    SM_YVIRTUALSCREEN = 77
    SM_CXVIRTUALSCREEN = 78
    SM_CYVIRTUALSCREEN = 79

    SendInput = user32.SendInput
    SendInput.argtypes = [wintypes.UINT, ctypes.POINTER(INPUT), ctypes.c_int]
    SendInput.restype = wintypes.UINT


class InputController:
    """High-performance mouse and keyboard controller"""
    def __init__(self):
        self.is_windows = IS_WINDOWS
        self._button_states = {"left": False, "right": False, "middle": False}
        self._pressed_keys = set()

    def move_rel(self, dx: int, dy: int):
        """Send relative mouse movement with near-zero latency"""
        if not dx and not dy:
            return

        if self.is_windows:
            inp = INPUT(type=INPUT_MOUSE)
            inp.mi.dx = int(dx)
            inp.mi.dy = int(dy)
            inp.mi.mouseData = 0
            inp.mi.dwFlags = MOUSEEVENTF_MOVE
            inp.mi.time = 0
            inp.mi.dwExtraInfo = 0
            SendInput(1, ctypes.byref(inp), ctypes.sizeof(INPUT))
        elif pyautogui:
            pyautogui.moveRel(dx, dy)

    def move_abs(self, norm_x: float, norm_y: float):
        """
        Move to normalized screen coordinates (0.0 to 1.0)
        Properly supports multi-monitor virtual desktop bounds on Windows.
        """
        norm_x = max(0.0, min(1.0, float(norm_x)))
        norm_y = max(0.0, min(1.0, float(norm_y)))

        if self.is_windows:
            vx = user32.GetSystemMetrics(SM_XVIRTUALSCREEN)
            vy = user32.GetSystemMetrics(SM_YVIRTUALSCREEN)
            vw = user32.GetSystemMetrics(SM_CXVIRTUALSCREEN)
            vh = user32.GetSystemMetrics(SM_CYVIRTUALSCREEN)

            if vw <= 0 or vh <= 0:
                vw = user32.GetSystemMetrics(0)
                vh = user32.GetSystemMetrics(1)
                vx = 0
                vy = 0

            # Absolute coordinates mapped to 0..65535 range
            abs_x = int(norm_x * 65535)
            abs_y = int(norm_y * 65535)

            inp = INPUT(type=INPUT_MOUSE)
            inp.mi.dx = abs_x
            inp.mi.dy = abs_y
            inp.mi.mouseData = 0
            inp.mi.dwFlags = MOUSEEVENTF_MOVE | MOUSEEVENTF_ABSOLUTE | MOUSEEVENTF_VIRTUALDESK
            inp.mi.time = 0
            inp.mi.dwExtraInfo = 0
            SendInput(1, ctypes.byref(inp), ctypes.sizeof(INPUT))
        elif pyautogui:
            sw, sh = pyautogui.size()
            pyautogui.moveTo(int(norm_x * sw), int(norm_y * sh))

    def mouse_down(self, button: str = "left"):
        """Press and hold mouse button"""
        button = button.lower()
        self._button_states[button] = True
        if self.is_windows:
            flag = MOUSEEVENTF_LEFTDOWN
            if button == "right":
                flag = MOUSEEVENTF_RIGHTDOWN
            elif button == "middle":
                flag = MOUSEEVENTF_MIDDLEDOWN

            inp = INPUT(type=INPUT_MOUSE)
            inp.mi.dx = 0
            inp.mi.dy = 0
            inp.mi.mouseData = 0
            inp.mi.dwFlags = flag
            inp.mi.time = 0
            inp.mi.dwExtraInfo = 0
            SendInput(1, ctypes.byref(inp), ctypes.sizeof(INPUT))
        elif pyautogui:
            pyautogui.mouseDown(button=button)

    def mouse_up(self, button: str = "left"):
        """Release mouse button"""
        button = button.lower()
        self._button_states[button] = False
        if self.is_windows:
            flag = MOUSEEVENTF_LEFTUP
            if button == "right":
                flag = MOUSEEVENTF_RIGHTUP
            elif button == "middle":
                flag = MOUSEEVENTF_MIDDLEUP

            inp = INPUT(type=INPUT_MOUSE)
            inp.mi.dx = 0
            inp.mi.dy = 0
            inp.mi.mouseData = 0
            inp.mi.dwFlags = flag
            inp.mi.time = 0
            inp.mi.dwExtraInfo = 0
            SendInput(1, ctypes.byref(inp), ctypes.sizeof(INPUT))
        elif pyautogui:
            pyautogui.mouseUp(button=button)

    def click(self, button: str = "left"):
        """Perform a quick click"""
        self.mouse_down(button)
        if self.is_windows:
            time.sleep(0.005)
        self.mouse_up(button)

    def double_click(self, button: str = "left"):
        """Perform a double click"""
        self.click(button)
        time.sleep(0.05)
        self.click(button)

    def scroll(self, delta_y: int = 0, delta_x: int = 0):
        """Scroll vertically or horizontally"""
        if self.is_windows:
            inputs = []
            if delta_y != 0:
                inp_y = INPUT(type=INPUT_MOUSE)
                inp_y.mi.dx = 0
                inp_y.mi.dy = 0
                inp_y.mi.mouseData = int(delta_y * 120) if abs(delta_y) < 20 else int(delta_y)
                inp_y.mi.dwFlags = MOUSEEVENTF_WHEEL
                inp_y.mi.time = 0
                inp_y.mi.dwExtraInfo = 0
                inputs.append(inp_y)

            if delta_x != 0:
                inp_x = INPUT(type=INPUT_MOUSE)
                inp_x.mi.dx = 0
                inp_x.mi.dy = 0
                inp_x.mi.mouseData = int(delta_x * 120) if abs(delta_x) < 20 else int(delta_x)
                inp_x.mi.dwFlags = MOUSEEVENTF_HWHEEL
                inp_x.mi.time = 0
                inp_x.mi.dwExtraInfo = 0
                inputs.append(inp_x)

            if inputs:
                arr = (INPUT * len(inputs))(*inputs)
                SendInput(len(inputs), arr, ctypes.sizeof(INPUT))
        elif pyautogui:
            if delta_y != 0:
                pyautogui.scroll(delta_y)
            if delta_x != 0 and hasattr(pyautogui, 'hscroll'):
                pyautogui.hscroll(delta_x)

    def _send_vk(self, vk: int):
        """Send virtual key press and release"""
        if self.is_windows:
            inp_down = INPUT(type=INPUT_KEYBOARD)
            inp_down.ki.wVk = vk
            inp_down.ki.wScan = 0
            inp_down.ki.dwFlags = KEYEVENTF_EXTENDEDKEY
            inp_down.ki.time = 0
            inp_down.ki.dwExtraInfo = 0

            inp_up = INPUT(type=INPUT_KEYBOARD)
            inp_up.ki.wVk = vk
            inp_up.ki.wScan = 0
            inp_up.ki.dwFlags = KEYEVENTF_EXTENDEDKEY | KEYEVENTF_KEYUP
            inp_up.ki.time = 0
            inp_up.ki.dwExtraInfo = 0

            arr = (INPUT * 2)(inp_down, inp_up)
            SendInput(2, arr, ctypes.sizeof(INPUT))
        elif pyautogui:
            pass

    def presentation_action(self, action: str):
        """Execute presentation command"""
        action = action.lower().strip()
        if not self.is_windows:
            return

        mapping = {
            "next": VK_RIGHT,
            "prev": VK_LEFT,
            "f5": VK_F5,
            "start": VK_F5,
            "esc": VK_ESCAPE,
            "stop": VK_ESCAPE,
            "black": VK_B,
            "white": VK_W
        }
        vk = mapping.get(action)
        if vk:
            self._send_vk(vk)

    def media_action(self, action: str):
        """Execute media key command"""
        action = action.lower().strip()
        if not self.is_windows:
            return

        mapping = {
            "volup": VK_VOLUME_UP,
            "volume_up": VK_VOLUME_UP,
            "voldown": VK_VOLUME_DOWN,
            "volume_down": VK_VOLUME_DOWN,
            "volmute": VK_VOLUME_MUTE,
            "mute": VK_VOLUME_MUTE,
            "playpause": VK_MEDIA_PLAY_PAUSE,
            "play_pause": VK_MEDIA_PLAY_PAUSE,
            "next": VK_MEDIA_NEXT_TRACK,
            "prev": VK_MEDIA_PREV_TRACK
        }
        vk = mapping.get(action)
        if vk:
            self._send_vk(vk)

    def type_text(self, text: str):
        """Type unicode text into active window"""
        if self.is_windows:
            inputs = []
            for char in text:
                code = ord(char)
                inp_down = INPUT(type=INPUT_KEYBOARD)
                inp_down.ki.wVk = 0
                inp_down.ki.wScan = code
                inp_down.ki.dwFlags = KEYEVENTF_UNICODE
                inp_down.ki.time = 0
                inp_down.ki.dwExtraInfo = 0

                inp_up = INPUT(type=INPUT_KEYBOARD)
                inp_up.ki.wVk = 0
                inp_up.ki.wScan = code
                inp_up.ki.dwFlags = KEYEVENTF_UNICODE | KEYEVENTF_KEYUP
                inp_up.ki.time = 0
                inp_up.ki.dwExtraInfo = 0

                inputs.extend([inp_down, inp_up])

            if inputs:
                arr = (INPUT * len(inputs))(*inputs)
                SendInput(len(inputs), arr, ctypes.sizeof(INPUT))
        elif pyautogui:
            pyautogui.write(text)

    def execute_macro(self, action: str, keys: list):
        """Executes a custom macro sequence or key combination (G Hub style)"""
        if pyautogui and keys:
            try:
                # Normaliza nomes de teclas comuns
                key_map = {
                    "ctrl": "ctrl",
                    "shift": "shift",
                    "alt": "alt",
                    "win": "win",
                    "enter": "enter",
                    "esc": "esc",
                    "tab": "tab",
                    "backspace": "backspace",
                    "left": "left",
                    "right": "right",
                    "up": "up",
                    "down": "down",
                    "f5": "f5",
                    "b": "b"
                }
                mapped_keys = [key_map.get(k.lower(), k.lower()) for k in keys]
                
                if action == "key_combo":
                    pyautogui.hotkey(*mapped_keys)
                elif action == "key":
                    for k in mapped_keys:
                        pyautogui.press(k)
                elif action == "media":
                    for k in keys:
                        self.media_action(k)
            except Exception:
                pass

    def key_down(self, key: str):
        """Press and hold a key down (for continuous game movements like WASD/Sprint).
        On Windows uses SendInput with proper VK codes and KEYEVENTF_EXTENDEDKEY for arrow keys.
        """
        norm_key = key.lower().strip()
        if not norm_key:
            return

        if self.is_windows:
            # Map key name → (vk_code, needs_extended_flag)
            VK_MAP = {
                "up":          (0x26, True),
                "arrowup":     (0x26, True),
                "arrow_up":    (0x26, True),
                "down":        (0x28, True),
                "arrowdown":   (0x28, True),
                "arrow_down":  (0x28, True),
                "left":        (0x25, True),
                "arrowleft":   (0x25, True),
                "arrow_left":  (0x25, True),
                "right":       (0x27, True),
                "arrowright":  (0x27, True),
                "arrow_right": (0x27, True),
                "space":     (0x20, False),
                "shift":     (0x10, False),
                "lshift":    (0xA0, False),
                "rshift":    (0xA1, False),
                "ctrl":      (0x11, False),
                "lctrl":     (0xA2, False),
                "rctrl":     (0xA3, False),
                "alt":       (0x12, False),
                "lalt":      (0xA4, False),
                "ralt":      (0xA5, True),
                "enter":     (0x0D, False),
                "esc":       (0x1B, False),
                "tab":       (0x09, False),
                "backspace": (0x08, False),
                "delete":    (0x2E, True),
                "home":      (0x24, True),
                "end":       (0x23, True),
                "pageup":    (0x21, True),
                "pagedown":  (0x22, True),
                "insert":    (0x2D, True),
                "f1":  (0x70, False), "f2":  (0x71, False),
                "f3":  (0x72, False), "f4":  (0x73, False),
                "f5":  (0x74, False), "f6":  (0x75, False),
                "f7":  (0x76, False), "f8":  (0x77, False),
                "f9":  (0x78, False), "f10": (0x79, False),
                "f11": (0x7A, False), "f12": (0x7B, False),
                # Letters a-z → VK codes 0x41-0x5A
                **{chr(c): (0x41 + (c - ord('a')), False) for c in range(ord('a'), ord('z') + 1)},
                # Digits 0-9 → VK codes 0x30-0x39
                **{str(d): (0x30 + d, False) for d in range(10)},
            }
            entry = VK_MAP.get(norm_key)
            if entry:
                vk, extended = entry
                scan = user32.MapVirtualKeyW(vk, 0)
                flags = KEYEVENTF_EXTENDEDKEY if extended else 0
                inp = INPUT(type=INPUT_KEYBOARD)
                inp.ki.wVk = vk
                inp.ki.wScan = scan
                inp.ki.dwFlags = flags
                inp.ki.time = 0
                inp.ki.dwExtraInfo = 0
                SendInput(1, ctypes.byref(inp), ctypes.sizeof(INPUT))
                self._pressed_keys.add(norm_key)
                if pyautogui:
                    try:
                        pyautogui.keyDown(norm_key)
                    except Exception:
                        pass
                return
            # Fallback for unmapped keys: try pyautogui
            if pyautogui:
                try:
                    pyautogui.keyDown(norm_key)
                    self._pressed_keys.add(norm_key)
                except Exception:
                    pass
        else:
            if pyautogui:
                try:
                    pyautogui.keyDown(norm_key)
                    self._pressed_keys.add(norm_key)
                except Exception:
                    pass

    def key_up(self, key: str):
        """Release a held key.
        On Windows uses SendInput with KEYEVENTF_KEYUP and proper VK/extended codes.
        """
        norm_key = key.lower().strip()
        if not norm_key:
            return
        self._pressed_keys.discard(norm_key)

        if self.is_windows:
            VK_MAP = {
                "up":          (0x26, True),
                "arrowup":     (0x26, True),
                "arrow_up":    (0x26, True),
                "down":        (0x28, True),
                "arrowdown":   (0x28, True),
                "arrow_down":  (0x28, True),
                "left":        (0x25, True),
                "arrowleft":   (0x25, True),
                "arrow_left":  (0x25, True),
                "right":       (0x27, True),
                "arrowright":  (0x27, True),
                "arrow_right": (0x27, True),
                "space":     (0x20, False),
                "shift":     (0x10, False),
                "lshift":    (0xA0, False),
                "rshift":    (0xA1, False),
                "ctrl":      (0x11, False),
                "lctrl":     (0xA2, False),
                "rctrl":     (0xA3, False),
                "alt":       (0x12, False),
                "lalt":      (0xA4, False),
                "ralt":      (0xA5, True),
                "enter":     (0x0D, False),
                "esc":       (0x1B, False),
                "tab":       (0x09, False),
                "backspace": (0x08, False),
                "delete":    (0x2E, True),
                "home":      (0x24, True),
                "end":       (0x23, True),
                "pageup":    (0x21, True),
                "pagedown":  (0x22, True),
                "insert":    (0x2D, True),
                "f1":  (0x70, False), "f2":  (0x71, False),
                "f3":  (0x72, False), "f4":  (0x73, False),
                "f5":  (0x74, False), "f6":  (0x75, False),
                "f7":  (0x76, False), "f8":  (0x77, False),
                "f9":  (0x78, False), "f10": (0x79, False),
                "f11": (0x7A, False), "f12": (0x7B, False),
                **{chr(c): (0x41 + (c - ord('a')), False) for c in range(ord('a'), ord('z') + 1)},
                **{str(d): (0x30 + d, False) for d in range(10)},
            }
            entry = VK_MAP.get(norm_key)
            if entry:
                vk, extended = entry
                scan = user32.MapVirtualKeyW(vk, 0)
                flags = KEYEVENTF_KEYUP | (KEYEVENTF_EXTENDEDKEY if extended else 0)
                inp = INPUT(type=INPUT_KEYBOARD)
                inp.ki.wVk = vk
                inp.ki.wScan = scan
                inp.ki.dwFlags = flags
                inp.ki.time = 0
                inp.ki.dwExtraInfo = 0
                SendInput(1, ctypes.byref(inp), ctypes.sizeof(INPUT))
                if pyautogui:
                    try:
                        pyautogui.keyUp(norm_key)
                    except Exception:
                        pass
                return
            if pyautogui:
                try:
                    pyautogui.keyUp(norm_key)
                except Exception:
                    pass
        else:
            if pyautogui:
                try:
                    pyautogui.keyUp(norm_key)
                except Exception:
                    pass

    def release_all(self):
        """Release any stuck mouse buttons and held keys"""
        for btn, is_down in list(self._button_states.items()):
            if is_down:
                self.mouse_up(btn)
        for k in list(self._pressed_keys):
            try:
                self.key_up(k)
            except Exception:
                pass
        self._pressed_keys.clear()
