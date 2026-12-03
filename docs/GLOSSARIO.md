# Glossário

Cada termo traz o significado geral e, quando existe, **como aparece neste projeto**.

| Termo | O que é |
|---|---|
| **AOSP** | Android Open Source Project: o código-base aberto do Android. O Oculus Go roda um Android 7.1.1 derivado dele. **Este projeto não compila o AOSP**: ele patcheia o firmware oficial |
| **Android Framework** | As bibliotecas Java do sistema (`framework.jar`, `services.jar`): ActivityManager, PackageManager… O upstream altera o `services.jar` (patch de `compareSignatures`) |
| **HAL** | Hardware Abstraction Layer: a camada que liga o framework aos drivers (câmera, sensores, áudio). Não alteramos HALs |
| **Kernel** | O núcleo Linux. O do Go é o 3.18.31, **sem overlayfs** (por isso o Magisk não sobrepõe `/system`) |
| **Device Tree** | Descrição do hardware passada ao kernel no boot. Não alteramos |
| **VrApi** | A API nativa da Meta/Oculus para apps VR do Go (renderização, tracking 3DoF, controle). Preservada: nenhum patch a toca |
| **OpenXR** | Padrão aberto da Khronos para apps XR. **Não** há runtime OpenXR neste projeto ainda |
| **Monado** | Runtime OpenXR de código aberto. Investigação futura; não é solução automática para 6DoF |
| **Compositor** | Quem junta as superfícies (apps, painéis) e envia ao display. No Go, o VrShell compõe os apps no mundo VR |
| **Surface** | Buffer de pixels em que um app desenha. Um `ActivityView` liga um app a uma Surface |
| **Activity** | Uma tela de um app Android. Um *task* é uma pilha de Activities; um *stack* agrupa tasks |
| **Virtual Display** | Um display criado por software, com seu próprio tamanho. O `ActivityView` usa um por janela embutida |
| **ActivityView** | Classe oculta do Android 7 que embute uma Activity de outro app num View. Exige `MANAGE_ACTIVITY_STACKS` (somente em `/system/priv-app`) e `allowEmbedded="true"` no app embutido |
| **priv-app** | Pasta `/system/priv-app`: apps do sistema com permissões `signature|privileged` |
| **SLAM / VIO** | Mapeamento e localização simultâneos / odometria visual-inercial: estimam pose usando câmera (+ IMU). Seria usado no 6DoF experimental via celular, **não implementado** |
| **IMU** | Unidade de medição inercial (giroscópio + acelerômetro). O Go faz seu 3DoF pela VrApi, não pelo `SensorManager` |
| **KTX** | Contêiner de **textura** (não de cena). Os "ambientes" do Go são arquivos KTX 1 em ASTC 4×4 sRGB, 4096×2048 |
| **GLB / glTF** | Formato de cena/modelo 3D. Não é o formato dos ambientes do Go |
| **ASTC** | Formato de compressão de textura de GPU (Adreno 530 suporta) |
| **APK** | Pacote de app Android |
| **Supabase** | Backend aberto (PostgreSQL + Auth + Storage + Edge Functions). Base da Pacific Store |
| **RLS** | Row Level Security: regras do PostgreSQL que dizem quais linhas cada usuário pode ver/alterar. Na loja, tudo é privado por padrão |
| **Thermal throttling** | O sistema reduz a frequência para esfriar. Este projeto **não** desliga proteções térmicas |
| **A/B slots** | Dois conjuntos de partições (`_a`, `_b`). O `_a` guarda o stock; o `_b`, o PacificLifeROM |
| **dm-verity** | Verificação de integridade da partição `/system`. O boot patcheado a desliga (`KEEPVERITY=false`) |
| **Magisk** | Ferramenta de root. Aqui na v30.7 |
| **Hermes** | Motor JavaScript do React Native; o bundle do Home é bytecode Hermes (HBC v74) |
| **Panel / VrShell** | Painéis flutuantes da Home do Go são apps com um `PanelService` que o VrShell liga **por nome** |
