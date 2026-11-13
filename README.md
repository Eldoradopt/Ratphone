# Ratphone - Air Mouse

Uma app Android que transforma o seu telemóvel num Air Mouse com múltiplos modos de controlo, permitindo controlar o cursor do PC usando sensores ou touchpad.

![Android](https://img.shields.io/badge/Android-5.0%2B-green)
![Kotlin](https://img.shields.io/badge/Kotlin-1.8-blue)
![Python](https://img.shields.io/badge/Python-3.11%2B-yellow)
![License](https://img.shields.io/badge/License-MIT-orange)

## 🎯 Funcionalidades

### 3 Modos de Operação

1. **🖱️ Rato** - Rato normal com acelerómetro
   - Movimento apenas nos eixos X e Y (sem deriva de eixo Z)
   - Incline o telemóvel para mover o cursor
   - Ideal para uso quotidiano

2. **🎮 Poteiro** - Air mouse com giroscópio
   - Usa giroscópio para controlo preciso (sem deriva)
   - Mais preciso que acelerómetro
   - Ideal para apresentações
   - **Laser Pointer opcional** - Ative para modo de apresentação

3. **📱 Touchpad** - Touchpad virtual
   - Não usa sensores
   - Arraste o dedo na tela para mover o cursor
   - Botões virtuais para clique esquerdo/direito
   - Alternativa quando sensores não disponíveis

### Funcionalidades Adicionais

- **Conectividade Wi-Fi**: Conecte-se via TCP/IP (mais estável que Bluetooth)
- **Movimento Relativo**: Sensibilidade ajustável para cada modo
- **Controlos de Clique**: Botões no ecrã para clique esquerdo e direito
- **Recentrar**: Redefina a orientação neutra do telemóvel
- **Configurações**: Ajuste sensibilidade, taxa de atualização, zona morta e suavização
- **QR Code**: Servidor gera QR code para conexão rápida (opcional)

## 🏗️ Como Funciona

1. **App Android**: Usa acelerómetro, giroscópio ou touch input para detetar movimento
2. **Wi-Fi**: Envia dados de movimento para o PC via TCP/IP
3. **Servidor PC**: Recebe comandos e controla o rato usando PyAutoGUI

## 📦 Arquitetura

- **Android**: Kotlin + Jetpack Compose + Material 3
- **Servidor PC**: Python 3.11+ + Sockets TCP + PyAutoGUI
- **Comunicação**: Protocolo de texto simples sobre TCP/IP

## 🚀 Instalação

### Para Usuários Finais (Recomendado)

Baixe o pacote `Ratphone-v1.0.zip` que contém:
- `RatphoneServer.exe` - Servidor Windows (não requer Python)
- `install.bat` - Instalador automático
- `APK/Ratphone-v1.0.apk` - App Android
- `README_INSTALL.md` - Instruções detalhadas

#### No PC (Windows)
1. Extraia o arquivo `RatphoneServer.zip`
2. Execute `install.bat` (instalação automática) ou `RatphoneServer.exe` (manual)
3. A interface gráfica abrirá - clique em "Iniciar Servidor"

#### No Telefone (Android)
1. Instale o APK `Ratphone-v1.0.apk`
2. Conecte-se à mesma rede Wi-Fi do PC
3. Abra a app e conecte usando o IP mostrado no PC

Para instruções detalhadas, veja [pc_server/README_INSTALL.md](pc_server/README_INSTALL.md).

### Para Desenvolvedores

#### App Android
1. Abra o projeto no Android Studio
2. Sincronize o Gradle
3. Compile e instale (mínimo API 26)

#### Servidor PC
1. Instale dependências: `cd pc_server && pip install -r requirements.txt`
2. Execute: `python server.py` ou `python gui.py` (interface gráfica)

## 📖 Utilização

1. **Inicie o servidor Python** no PC
2. **Conecte o telemóvel à mesma rede Wi-Fi** do PC
3. **Abra a app Ratphone** no telemóvel Android
4. **Na aba "IP"**, insira o endereço IP do PC (mostrado pelo servidor)
5. **Clique em "Conectar"**
6. **Escolha o modo**:
   - **Rato**: Incline o telemóvel para mover o cursor
   - **Poteiro**: Use giroscópio para controlo preciso, ative laser pointer se desejar
   - **Touchpad**: Arraste o dedo na área touchpad
7. **Use os botões** para clique esquerdo/direito
8. **Na aba "Definições"**, ajuste sensibilidade e outros parâmetros

## 📡 Protocolo de Comunicação

A app envia comandos de texto simples:

- `m<dx>,<dy>` - Mover cursor por dx, dy pixéis (ex: `m10,-5`)
- `cl` - Clique esquerdo
- `cr` - Clique direito
- `sc<delta>` - Scroll vertical (ex: `sc5`)
- `lon` - Ativar laser pointer
- `loff` - Desativar laser pointer
- `l<length>,<angle>` - Atualizar laser
- `lc<color>` - Definir cor do laser

## 🎮 Comparação de Modos

| Modo | Sensor | Precisão | Bateria | Uso Recomendado |
|------|--------|----------|---------|-----------------|
| Rato | Acelerómetro | Média | Média | Uso quotidiano |
| Poteiro | Giroscópio | Alta | Alta | Apresentações |
| Touchpad | Touch input | Alta | Baixa | Sem sensores |

## 🔧 Por que Wi-Fi em vez de Bluetooth?

**Wi-Fi (Esta solução):**
- ✅ Funciona perfeitamente no Windows
- ✅ Não requer emparelhamento
- ✅ Mais rápido e estável
- ✅ Configuração simples
- ✅ Sem dependências complexas

**Bluetooth (Não usado):**
- ❌ Suporte limitado no Windows
- ❌ Requer emparelhamento
- ❌ Dependências complexas (PyBluez)
- ❌ Portas COM virtuais podem não funcionar

## 🛠️ Requisitos

### Android
- Android 7.0 (API 26) ou superior
- Acelerómetro (obrigatório)
- Giroscópio (opcional, para modo Poteiro)
- Conexão Wi-Fi

### PC
- Windows, macOS ou Linux
- Python 3.11 ou superior
- PyAutoGUI
- Conexão Wi-Fi

## 📝 Roadmap

- [ ] Scanner QR code no Android
- [ ] Cursor custom com laser pointer real no PC
- [ ] Perfil de sensibilidade por modo
- [ ] Macros de comandos
- [ ] Feedback háptico nos cliques
- [ ] Suporte a scroll com gestos
- [ ] Suporte a zoom com pinch

## 🤝 Contribuindo

Contribuições são bem-vindas! Sinta-se à vontade para abrir issues ou pull requests.

## 📄 Licença

MIT License - veja [LICENSE](LICENSE) para detalhes

## 📧 Contacto

Para questões ou sugestões, abra uma issue no GitHub.
