import sys
import os
import winreg

def add_to_startup():
    """Adiciona executável ao startup do Windows"""
    exe_path = os.path.abspath("RatphoneServer.exe")
    
    try:
        key = winreg.OpenKey(
            winreg.HKEY_CURRENT_USER,
            "Software\\Microsoft\\Windows\\CurrentVersion\\Run",
            0,
            winreg.KEY_SET_VALUE
        )
        winreg.SetValueEx(key, "RatphoneServer", 0, exe_path)
        winreg.CloseKey(key)
        print("✓ Adicionado ao startup do Windows")
        return True
    except Exception as e:
        print(f"✗ Erro ao adicionar ao startup: {e}")
        return False

def remove_from_startup():
    """Remove do startup do Windows"""
    try:
        key = winreg.OpenKey(
            winreg.HKEY_CURRENT_USER,
            "Software\\Microsoft\\Windows\\CurrentVersion\\Run",
            0,
            winreg.KEY_SET_VALUE
        )
        winreg.DeleteValue(key, "RatphoneServer")
        winreg.CloseKey(key)
        print("✓ Removido do startup do Windows")
        return True
    except Exception as e:
        print(f"✗ Erro ao remover do startup: {e}")
        return False

if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "remove":
        remove_from_startup()
    else:
        add_to_startup()
