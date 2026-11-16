# Servidor PC Air Mouse (Wi-Fi) v2.0

Este é o servidor de alta performance que funciona no seu PC e recebe comandos TCP/UDP da app Android para controlar o cursor do rato, apresentações e multimédia.

## Novidades da Versão 2.0
- **Motor C-Speed (SendInput via ctypes)**: Latência mínima sem atrasos artificiais ou sobrecarga do PyAutoGUI.
- **Suporte Híbrido TCP + UDP**: Movimento contínuo via UDP sem buffer de espera e TCP com `TCP_NODELAY` ativado.
- **Auto-Discovery LAN (UDP Beacon)**: O telemóvel descobre o PC na rede local automaticamente.
- **Interface Gráfica Moderna**:
  - Exibição de **QR Code embutido diretamente na janela**.
  - Seleção inteligente de interface de rede (Wi-Fi vs Ethernet vs VPNs).
  - Medidor de telemetria em tempo real (PPS - Pacotes por segundo e cliente conectado).
  - **Minimização para a Bandeja do Sistema (System Tray)** via `pystray`.
  - Executável limpo em segundo plano sem janela preta de terminal (`console=False`).
- **Suporte a Múltiplos Monitores**: Coordenadas virtuais completas para posicionamento absoluto.
- **Controlo de Apresentações e Multimédia**: Teclas F5/Esc/Slides e volume/mudo.

## Requisitos

- Python 3.8+ (ou usar o executável compilado `RatphoneServer.exe`)
- PC e telemóvel na mesma rede Wi-Fi

## Instalação

1. Instale as dependências Python:
```bash
pip install -r requirements.txt
```

2. Verifique a versão do Python:
```bash
python --version
```

## Utilização

### 1. Iniciar o Servidor no PC

Execute o servidor:
```bash
python server.py
```

O servidor irá mostrar:
- O endereço IP do PC
- A porta TCP (padrão: 5000)
- Instruções para conectar

**Exemplo de saída:**
```
==================================================
Ratphone Air Mouse - Servidor PC (Wi-Fi)
==================================================

Nome do Serviço: Ratphone Air Mouse
Endereço IP: 192.168.1.100
Porta TCP: 5000

📱 No telemóvel Android:
   1. Conecte-se à mesma rede Wi-Fi do PC
   2. Na app, insira o IP: 192.168.1.100
   3. Porta: 5000

Pressione Ctrl+C para parar o servidor
--------------------------------------------------
✓ Servidor iniciado em 0.0.0.0:5000
A aguardar ligação...
```

### 2. Conectar no Telemóvel Android

1. **Conecte-se à mesma rede Wi-Fi** do PC
2. **Abra a app Ratphone**
3. **Insira o endereço IP** do PC (mostrado pelo servidor)
4. **Clique em "Conectar"**
5. Uma vez conectado, incline o telemóvel para controlar o cursor

## Comandos

O servidor aceita comandos de texto simples:

- `m<dx>,<dy>` - Mover cursor por dx, dy pixéis
- `cl` - Clique esquerdo
- `cr` - Clique direito
- `s<valor>` - Atualização de sensibilidade

## Resolução de Problemas

### "Nenhuma ligação recebida"

**Causa**: Telemóvel e PC não estão na mesma rede ou firewall bloqueando.

**Solução**:
1. Verifique se ambos estão na mesma rede Wi-Fi
2. Desative temporariamente o firewall do Windows
3. Verifique se o endereço IP está correto
4. Tente usar o IP `127.0.0.1` se estiver testando no mesmo PC

### "Falha na conexão" no Android

**Causa**: Endereço IP incorreto ou porta bloqueada.

**Solução**:
1. Verifique o IP do PC no servidor
2. Certifique-se de que o firewall permite conexões na porta 5000
3. Tente desativar o VPN se estiver a usar
4. Verifique se o telemóvel está conectado ao Wi-Fi (não dados móveis)

### Como encontrar o IP do PC

**Windows:**
1. Abra o Prompt de Comando
2. Execute: `ipconfig`
3. Procure por "IPv4 Address" em "Adaptador de rede sem fio"

**Alternativa:**
O servidor mostra automaticamente o IP quando inicia.

### Firewall Windows

Se o firewall bloquear a conexão:

1. **Abra o Firewall do Windows Defender**
2. **Configurações avançadas**
3. **Regras de entrada** > **Nova regra**
4. **Porta** > **TCP** > **Porta específica: 5000**
5. **Permitir a conexão**
6. Selecione todos os perfis (Domínio, Privado, Público)
7. Dê um nome (ex: "Ratphone Air Mouse")

### Latência

**Causa**: Latência de rede Wi-Fi.

**Solução**:
- Ajuste a sensibilidade na app Android
- Mantenha o telemóvel próximo do router Wi-Fi
- Use rede 5GHz se disponível (menos latência que 2.4GHz)

## Vantagens do Wi-Fi vs Bluetooth

### Wi-Fi (Esta solução)
✅ Funciona perfeitamente no Windows
✅ Não requer emparelhamento
✅ Mais rápido e estável
✅ Configuração simples
✅ Funciona com qualquer telemóvel com Wi-Fi

### Bluetooth (Não usado)
❌ Suporte limitado no Windows
❌ Requer emparelhamento
❌ Dependências complexas (PyBluez)
❌ Portas COM virtuais podem não funcionar

## Arquitetura

O servidor utiliza:
- **Sockets TCP/IP**: Comunicação de rede padrão
- **PyAutoGUI**: Controlo do rato do sistema
- **Thread**: Suporte multi-cliente (um de cada vez)

## Segurança

O PyAutoGUI inclui um mecanismo de segurança: se mover o rato para o canto superior esquerdo do ecrã, o programa encerra. Isto é útil se o cursor ficar fora de controlo.

## Notas Importantes

- **Mesma rede**: PC e telemóvel devem estar na mesma rede Wi-Fi
- **IP dinâmico**: O IP pode mudar se o router reiniciar
- **Firewall**: Pode ser necessário configurar o firewall
- **Uma ligação**: O servidor aceita apenas um dispositivo de cada vez
- **Porta fixa**: A porta 5000 pode ser alterada no código se necessário
