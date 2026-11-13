# Instalação do Ratphone Air Mouse

## No PC (Windows)

### Opção 1: Instalação Automática (Recomendada)

1. Extraia o arquivo `RatphoneServer.zip`
2. Execute `install.bat`
3. O servidor será:
   - Adicionado ao startup do Windows
   - Iniciado automaticamente
   - Mostrado na interface gráfica

### Opção 2: Manual

1. Extraia o arquivo `RatphoneServer.zip`
2. Execute `RatphoneServer.exe`
3. A interface gráfica abrirá
4. Clique em "Iniciar Servidor"

## No Telefone (Android)

1. Instale o APK `Ratphone-v1.0.apk`
2. Conecte-se à mesma rede Wi-Fi do PC
3. Abra a app

## Conectar

### Via QR Code (Mais Fácil)
1. No PC, clique em "Mostrar QR Code" na interface
2. QR code será gerado e aberto
3. No telefone, copie o IP manualmente da janela QR
4. Na app, na aba "IP", digite o IP
5. Clique em "Conectar"

### Via IP Manual
1. No PC, anote o IP mostrado na interface (ex: 192.168.1.100)
2. No telefone, na aba "IP", digite o IP
3. Clique em "Conectar"

## Funcionalidades

### 3 Modos de Operação

1. **Rato** - Rato normal com acelerómetro
2. **Poteiro** - Air mouse com giroscópio (mais preciso)
3. **Touchpad** - Touchpad virtual sem sensores

### Laser Pointer

- Disponível no modo Poteiro
- Selecione a cor nas definições
- Ative o toggle no ecrã Poteiro
- Linha laser aparece no PC

## Configurações

Na aba "Definições" da app:
- Sensibilidade
- Taxa de atualização
- Zona morta
- Suavização
- Cor do laser

## Troubleshooting

### Firewall Windows
Se não conectar:
1. Pressione `Win + R`, digite `firewall.cpl`
2. Clique em "Permitir um aplicativo pelo Firewall"
3. Adicione `RatphoneServer.exe`
4. Permita redes privadas

### Anti-virus
Se o anti-vírus bloquear:
1. Adicione `RatphoneServer.exe` à lista de exceções
2. É um arquivo Python compilado, pode ser falso positivo

### Não aparece na mesma rede
- Verifique se ambos estão na mesma rede Wi-Fi
- Desative VPN no telefone e PC
- Tente reiniciar o roteador

## Parar o Servidor

### Método 1: Interface Gráfica
1. Clique em "Parar Servidor"
2. Ou feche a janela

### Método 2: Task Manager
1. Pressione `Ctrl + Shift + Esc`
2. Encontre `RatphoneServer.exe`
3. Clique em "Encerrar tarefa"

## Desinstalar

Execute `uninstall.bat` para:
- Parar o servidor
- Remover do startup do Windows

## Requisitos

### PC
- Windows 10 ou 11
- Conexão Wi-Fi

### Telefone
- Android 7.0 (API 26) ou superior
- Conexão Wi-Fi
- Acelerómetro (obrigatório)
- Giroscópio (opcional, para modo Poteiro)
