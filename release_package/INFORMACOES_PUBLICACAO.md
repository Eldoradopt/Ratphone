# 📦 Pacote Oficial de Publicação - Ratphone Air Mouse

Este diretório contém os artefactos finais prontos para entrega académica ao docente e publicação na **Google Play Store**.

---

## 1. Ficheiros Gerados

| Ficheiro | Descrição | Utilização |
| :--- | :--- | :--- |
| **`ratphone-release.aab`** | **Android App Bundle (.aab)** | **Ficheiro oficial exigido pela Google Play Store** para publicação na Play Console. |
| **`ratphone-release.apk`** | **Release APK Assinado** | Ficheiro `.apk` pronto a instalar em telemóveis físicos para teste, demonstração ou avaliação direta. |
| **`RatphoneServer.exe`** | **Servidor PC Windows** | Executável autónomo do servidor PC com baixa latência e suporte nativo a jogos (DirectInput/Win32). |
| **`ratphone-release.jks`** | **Keystore de Assinatura** | Chave criptográfica (RSA 2048-bit) usada para assinar a aplicação com validade de 10.000 dias. |

---

## 2. Metadados do Pacote (Package Information)

* **Nome do Pacote (Package Name / Application ID):** `com.ratphone.airmouse`
* **Nome da Aplicação:** `Ratphone - Air Mouse & Trackpad`
* **Versão do Código (Version Code):** `1`
* **Nome da Versão (Version Name):** `1.0`
* **SDK Mínimo (Min SDK):** `26` (Android 8.0 Oreo)
* **SDK Alvo (Target SDK):** `34` (Android 14 — cumpre o requisito obrigatório da Google Play Store)
* **Compilação:** Android Gradle Plugin 8.2 + Kotlin 1.9.20 + Jetpack Compose

---

## 3. Credenciais da Chave de Assinatura (Keystore)

* **Ficheiro:** `ratphone-release.jks`
* **Alias da Chave:** `ratphone`
* **Password da Keystore:** `ratphone2026`
* **Password da Chave:** `ratphone2026`
* **Certificado:** `CN=Ratphone, OU=DAM, O=IPT, L=Tomar, ST=Santarem, C=PT`

---

## 4. Instruções para o Professor / Publicação

1. **Para submeter na Google Play Console:**
   * Aceder a [Google Play Console](https://play.google.com/console).
   * Criar uma nova aplicação com o nome e detalhes fornecidos.
   * Na secção **Produção** ou **Testes Internos/Fechados**, carregar o ficheiro `ratphone-v1.0.aab`.
2. **Para teste imediato no telemóvel do docente:**
   * Enviar ou copiar o ficheiro `ratphone-v1.0-signed.apk` para o telemóvel e abrir para instalar diretamente.
