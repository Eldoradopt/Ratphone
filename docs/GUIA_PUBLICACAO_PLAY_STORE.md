# Guia Rápido de Publicação — Google Play Console (Aula)

Este guia resume os passos necessários para publicar o **Ratphone** (`pt.uptomar.dam2026.RatPhone`) na **Google Play Console** (em **Testes Internos** para avaliação rápida na aula, ou em Produção).

---

## 1. Alojar a Política de Privacidade (HTTPS gratuito em 2 minutos)

A Google Play Console exige um **URL público HTTPS** porque a app declara a permissão de **Câmara** (QR Code). Já criámos o ficheiro pronto em [`docs/privacy-policy.html`](privacy-policy.html).

1. Faz commit e `git push` da pasta `docs/` para o teu repositório no **GitHub**.
2. No GitHub, vai a **Settings → Pages**.
3. Em **Build and deployment**:
   - **Source**: `Deploy from a branch`
   - **Branch**: `main` (ou a tua branch principal) e pasta **`/docs`**.
4. Clica em **Save**. Após ~1 minuto, o GitHub mostra o URL público, por exemplo:
   `https://<teu-utilizador>.github.io/<teu-repo>/privacy-policy.html`
5. Cola esse URL em **Google Play Console → Política da app → Política de privacidade**.

---

## 2. Segurança dos Dados (Data Safety)

Na secção **Segurança dos dados** da Play Console:
- **A tua app recolhe ou partilha algum dos tipos de dados de utilizador obrigatórios?** → **Não**
  - A câmara lê apenas o QR Code localmente (sem gravar nem enviar imagens).
  - O Bluetooth tem `neverForLocation` e liga apenas ao PC do utilizador.
  - As preferências e perfis ficam guardados localmente (`SharedPreferences`).

---

## 3. Declarações de Permissões e Conteúdo

- **Anúncios:** Não contém anúncios.
- **Acesso à app:** Todas as funcionalidades estão disponíveis sem início de sessão.
- **Classificação etária (PEGI / IARC):** Preencher o questionário como ferramenta/utilitário sem conteúdo violento nem social (resultado esperado: PEGI 3 / Todos).
- **Público-alvo:** Selecionar **18+** (ou 13+) para evitar requisitos adicionais da política de Famílias caso não seja direcionada especificamente a crianças.

---

## 4. Gerar e Carregar o `.aab`

Antes de gerar um novo `.aab` para a Play Console, incrementa o `versionCode` em `app/build.gradle.kts` (atualmente `versionCode = 9`, `versionName = "1.9"`).

No terminal do projeto:
```powershell
.\gradlew.bat bundleRelease
```
O ficheiro gerado fica em `app/build/outputs/bundle/release/app-release.aab`.

### Para demonstração rápida na aula (Testes Internos)
1. Na Play Console, abre **Testes → Testes internos**.
2. Cria uma nova versão e carrega o `app-release.aab`.
3. Adiciona o teu e-mail e o do docente na lista de **Testadores** e partilha o link de convite — fica disponível em poucos minutos sem esperar dias pela revisão de Produção.
