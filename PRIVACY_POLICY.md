# Política de Privacidade — Ratphone

**Aplicação:** Ratphone (`pt.uptomar.dam2026.RatPhone`)  
**Contexto:** Projeto académico — Desenvolvimento de Aplicações Móveis (IPT)

A versão HTML pronta para alojar no GitHub Pages encontra-se em [docs/privacy-policy.html](docs/privacy-policy.html).

## Resumo
- **Sem recolha de dados pessoais:** A app não recolhe nome, e-mail, localização, anúncios nem analytics.
- **Câmara (`CAMERA`):** Usada apenas localmente para ler o QR Code de ligação ao PC. Nenhuma foto ou vídeo é guardado ou enviado.
- **Bluetooth (`BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN` com `neverForLocation`):** Usado apenas para ligar diretamente ao PC por RFCOMM, sem acesso à localização.
- **Rede / Internet (`INTERNET`, `ACCESS_WIFI_STATE`, `ACCESS_NETWORK_STATE`):** Comunicação local TCP com o servidor PC e sincronização opcional de perfis via API REST.
- **Armazenamento local:** Preferências e perfis são guardados localmente em `SharedPreferences`.
