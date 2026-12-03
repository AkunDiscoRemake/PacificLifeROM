# Arquitetura (2026-12-03)

Duas camadas independentes:

1. **Firmware.** `upstream-open-pacific/` (scripts que patcheiam o OTA oficial da Meta; roda em bash no WSL2) mais as **nossas camadas sobre uma CÓPIA da imagem**
   (`firmware/inject_priv_app.sh`, `inject_boot_splash.sh`, `inject_ca.sh`): recusam sobrescrever, tratam erro do `debugfs` como fatal, releem o que gravaram e comparam SHA-256.
   Entrega: `fastboot` do Windows → `system_b`; o slot `_a` guarda o stock. Bootloader nunca é gravado.
2. **Apps (`android/`, Java, API 25).** Compilam no Windows e instalam por `adb install -r`. Só o `pacific-desktop-host` precisa estar em `/system/priv-app`.

```
pacific-core   (puro + um pouco de Android)   perf/  apk/  companion/
   ├─ pacific-performance      monitor somente-leitura
   ├─ pacific-sideload         explorador + PackageInstaller + assinatura
   ├─ pacific-sdk              descoberta de recursos  ──► pacific-sdk-sample
   ├─ pacific-desktop-lab      experimento descartável
   └─ pacific-desktop-host     priv-app: ActivityView (3 apps) + gerenciador 2D (plano B)
backend/supabase/              migração SQL + testes de RLS (PostgreSQL local)
tools/                         ambiente, análise (somente leitura), navegador, boot, ambientes
```

## Regras que o código segue
* A lógica de decisão é **pura** e testada no PC (`FeatureEvaluator`, `ApkCompatibility`, `ApkVerifier`, `Frame`, `ReconnectPolicy`…); só uma camada fina toca o Android.
* Nada é inventado: o que o kernel não expõe aparece como "unavailable"; unidades inferidas são marcadas.
* Todo teste crítico foi **mutado** (quebrado de propósito) para provar que falha.
* Código da Meta nunca entra no git (`work/`, `*.apk`, `*.img`).

## Como o Go funciona (medido)
* Apps 2D: tela cheia no display 0; só uma Activity RESUMED por vez; o VrShell fica parado quando um app 2D está na frente.
* Painéis da Home: serviços `PanelService` que o VrShell liga **por nome** (um serviço desconhecido com a mesma ação foi ignorado).
* Painéis verificam a assinatura do VrShell: o OpenPacific re-assina, então cada painel precisa do patch de confiança (o navegador não tinha).
* `ActivityView`: exige `MANAGE_ACTIVITY_STACKS` (`signature|privileged`, só `/system/priv-app`) e `allowEmbedded="true"` no app embutido.
* Home: React Native/Hermes; rede nativa (libcurl) só HTTPS e com validação de certificado.
