#!/usr/bin/env python3
"""
Ratphone - Network Discovery and Interface Management
Discovers local network interfaces and runs a UDP beacon responder for automatic LAN pairing.
"""

import socket
import threading
import json
import os
import sys

try:
    import psutil
    PSUTIL_AVAILABLE = True
except ImportError:
    PSUTIL_AVAILABLE = False

DISCOVERY_PORT = 5001
DISCOVERY_MAGIC = "RATPHONE_DISCOVER"


def get_network_interfaces():
    """
    Returns list of available IPv4 interfaces:
    [{"name": str, "ip": str, "is_recommended": bool, "type": str}]
    """
    results = []
    
    if PSUTIL_AVAILABLE:
        try:
            addrs = psutil.net_if_addrs()
            stats = psutil.net_if_stats()
            
            for iface_name, iface_addrs in addrs.items():
                stat = stats.get(iface_name)
                # Skip down interfaces
                if stat and not stat.isup:
                    continue
                    
                lower_name = iface_name.lower()
                # Categorize interface
                is_virtual = any(k in lower_name for k in [
                    "vethernet", "wsl", "virtual", "vmware", "vbox", 
                    "radmin", "hamachi", "bluetooth", "loopback", "teredo", "tunnel"
                ])
                
                is_wifi = any(k in lower_name for k in ["wi-fi", "wifi", "wlan", "wireless"])
                is_ethernet = "ethernet" in lower_name or "eth" in lower_name
                
                for addr in iface_addrs:
                    if addr.family == socket.AF_INET:
                        ip = addr.address
                        # Filter out loopback and link-local
                        if ip.startswith("127.") or ip.startswith("169.254."):
                            continue
                            
                        itype = "Wi-Fi" if is_wifi else ("Ethernet" if is_ethernet else "Outro")
                        if is_virtual:
                            itype += " (Virtual/VPN)"
                            
                        is_recommended = is_wifi or (is_ethernet and not is_virtual)
                        results.append({
                            "name": iface_name,
                            "ip": ip,
                            "is_recommended": is_recommended,
                            "type": itype
                        })
        except Exception:
            pass

    # Fallback if psutil is unavailable or returned empty
    if not results:
        try:
            s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            s.connect(("8.8.8.8", 80))
            fallback_ip = s.getsockname()[0]
            s.close()
            results.append({
                "name": "Padrão",
                "ip": fallback_ip,
                "is_recommended": True,
                "type": "Rede Local"
            })
        except Exception:
            results.append({
                "name": "Localhost",
                "ip": "127.0.0.1",
                "is_recommended": False,
                "type": "Loopback"
            })

    # Sort so recommended (e.g. Wi-Fi) appears first
    results.sort(key=lambda x: (not x["is_recommended"], "Wi-Fi" not in x["type"]))
    return results


def get_best_local_ip():
    """Returns the single best IP address for Wi-Fi mobile clients to connect to"""
    ifaces = get_network_interfaces()
    if ifaces:
        return ifaces[0]["ip"]
    return "127.0.0.1"


class DiscoveryBeaconServer:
    """Listens for UDP broadcast discovery packets and responds to clients"""
    def __init__(self, tcp_port=5000, udp_port=5000, listen_port=DISCOVERY_PORT):
        self.tcp_port = tcp_port
        self.udp_port = udp_port
        self.listen_port = listen_port
        self.running = False
        self.sock = None
        self.thread = None

    def start(self):
        """Starts discovery listener in background thread"""
        if self.running:
            return
        self.running = True
        self.thread = threading.Thread(target=self._run, daemon=True, name="DiscoveryBeacon")
        self.thread.start()

    def _run(self):
        try:
            self.sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            self.sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            # Allow broadcast
            self.sock.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
            self.sock.bind(("", self.listen_port))
            self.sock.settimeout(1.0)
        except Exception as e:
            # Port may already be bound or blocked by firewall
            self.running = False
            return

        while self.running:
            try:
                data, addr = self.sock.recvfrom(1024)
                message = data.decode('utf-8', errors='ignore').strip()
                if DISCOVERY_MAGIC in message or "RATPHONE" in message.upper():
                    # Formulate discovery response
                    response_payload = {
                        "service": "Ratphone",
                        "version": "2.0",
                        "hostname": socket.gethostname(),
                        "tcp_port": self.tcp_port,
                        "udp_port": self.udp_port
                    }
                    resp_bytes = json.dumps(response_payload).encode('utf-8')
                    self.sock.sendto(resp_bytes, addr)
            except socket.timeout:
                continue
            except Exception:
                if not self.running:
                    break

    def stop(self):
        """Stops the discovery responder"""
        self.running = False
        if self.sock:
            try:
                self.sock.close()
            except Exception:
                pass
            self.sock = None
