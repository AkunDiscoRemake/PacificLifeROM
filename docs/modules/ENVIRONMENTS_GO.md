# Ambientes do Oculus Go (Home) — como funcionam e como trocar o servidor da Meta pelo local

**Status: INVESTIGAÇÃO (somente leitura). Nada foi alterado no aparelho nem na imagem.**
Premissa do usuário (confirmada pelo comportamento do Home): os servidores de ambientes da Meta para o Go **não existem mais**.

## O que o bundle do Home diz (VrHome `reactnative.bcbundle`, Hermes v74, decodificado com `hbctool`)
* Um ambiente é um item de **`home_cubemap_assets`**. A query GraphQL embutida é exatamente:
  `viewer() { home_cubemap_assets { creator_name, file_uri, horizontal_thumbnail_file_uri, id, spherical_thumbnail_file_uri, thumbnail_file_uri, title } }`
* Ela vai para `https://graph.oculus.com/graphql` (URL única no bundle; o `/etc/hosts` do OpenPacific já a bloqueia, por isso hoje a lista de ambientes falha).
* Fluxo (`EnvironmentUtils`): `initializeCubemapAssets from network` → `Fetched cubemap thumbnails from network` → despacha `setEnvironments` e grava em cache;
  com falha: `Could not load cached cubemap assets` / `Couldn't fetch cubemap assets` / erro `Null cubemap assets`.
  Também há `_retryCubemapAssetsFetch` e o aviso `Fetching cubemap assets from network with null access token` (o token pode ser relevante: **não testado**).
* Os 3 ambientes embutidos (bubbles, dome, passthrough) são "entitlements falsos" locais (`createFakeGoEnvironmentEntitlement`, `*_ENVIRONMENT_FAKE_PACKAGE_NAME`).
* A query de biblioteca **exclui** a categoria `ENVIRONMENTS` (ambientes não passam pelo provider do OCMS; confirmado: `content://com.oculus.ocms.library/environments` → `Invalid uri`).

## Formato do arquivo de ambiente (medido no stock `assets/first_time_nux_cubemap.ktx`)
KTX **1.1**, **1 face** (um panorama equiretangular 2:1, apesar do nome "cubemap"), **4096×2048**, **13 mips**,
`glInternalFormat 0x93D0` = **ASTC 4×4 sRGB**, `glBaseInternalFormat RGBA`, kv `KTXOrientation: S=r,T=d,R=i`. 11 184 996 bytes
(1 byte/pixel + mips: confere). Gerável com o `astcenc` (código aberto) a partir de panoramas (ex.: Poly Haven, CC0).
Vale também para o pedido original: **KTX é formato de textura**; aqui o "ambiente" É essa textura de panorama.

## Cache do Home no aparelho
`/data/data/com.oculus.vrshell.home/files/asynclocal/` guarda só `reduxPersist:library` e `reduxPersist:settings`; **nenhuma chave de ambientes hoje**
(cache de ambientes não existe, ou mora em outro lugar). Não dá para "pré-popular" o cache sem saber onde ele é lido.

## Rotas para um servidor local (a decidir; nenhuma implementada)
| Rota | Como | Risco |
|---|---|---|
| L1. Trocar a URL do GraphQL no bundle por `http://127.0.0.1:<porta>/graphql` e servir `home_cubemap_assets` com um servidor local no aparelho (app nosso) | patch de 1 string via `hbctool asm` + bundle de substituição (mecanismo já documentado no upstream) ou repack do VrHome | médio: toca a UI do Home; reversível (remover override / slot `_a`). **Não sabemos** se o Home aceita http em localhost nem se exige token |
| L2. Interceptar `graph.oculus.com` por HTTPS local | exigiria CA própria instalada no sistema | descartada (enfraquece TLS do aparelho inteiro) |
| L3. Só pré-popular cache | não sabemos onde | bloqueada por falta de informação |
Para L1, o servidor responderia ao restante do GraphQL (loja, entitlements) com resposta vazia imediata, em vez de falhar por timeout.

---
## Execução do teste L1 (2026-12-03) — resultado parcial e uma correção de rota
* **Bug encontrado e contornado:** o `hbctool` **não atualiza o campo de comprimento** de uma string editada com tamanho diferente: a releitura devolveu
  `'http://127.0.0.1:8765/gr'` (24 chars, com bytes da string vizinha). O script `tools/home/build-local-graph.sh` agora (1) exige comprimento igual,
  (2) relê o bundle novo e compara os 3 valores, (3) compara a sequência de instruções ignorando comentários (que embutem o texto das strings).
  Base usada: `http://127.0.0.1:8765/pa` (24 chars = `https://graph.oculus.com`; com `/graphql` e `/graphqlbatch` dá 32 e 37, os tamanhos originais).
* APK `VrHome_localgraph.apk` (assinado com a chave do projeto, bundle `Stored`, 67 312 181 bytes) **instalado como atualização** do app de sistema
  e depois **desinstalado** (`adb uninstall com.oculus.vrshell.home` restaurou `/system/app/VrHome`, mesma `versionCode`).
* O servidor local (`tools/home/local-graph-server.js`, via `adb reverse`) **não recebeu nenhuma requisição**. Isso NÃO prova que o Home não a faria:
  o VrShell não chegou a relançar o Home com o headset fora da cabeça. **Teste inconclusivo.**
* O desfazimento foi feito porque o navegador do Go "não abria" logo depois da instalação; para isolar a causa a Home voltou ao estado original.
  Se o navegador continuar sem abrir, a causa não é este patch.

---
## Conversor panorama → ambiente (executado em 2026-12-03)
`tools/environments/` — `build-astcenc.sh` (compila o ARM `astc-encoder` da fonte, v6.0.0, commit `18d7516`), `make_env_ktx.py`, `test_env_ktx.py`,
`make_test_panorama.py`, `run-pipeline-test.sh`.
* O KTX gerado a partir de um panorama **sintético** coincide com o stock da Meta em **todos** os campos do cabeçalho, no bloco chave-valor e no
  **tamanho total (11 184 996 bytes)**. Decodificado de volta: PSNR 66,7 dB (alto porque o panorama de teste é liso; **não** representa fotos).
* **Não verificado:** que o Home do Go *carrega* esse arquivo (só a estrutura foi comparada). Também são **palpite** os tamanhos das 3 miniaturas
  (`thumbnail` 270×270, `horizontal` 480×270, `spherical` 1024×512), deduzidos dos nomes dos campos da query.

---
## Resultado do teste L1 com o headset em uso (2026-12-03): **a rota L1 não funciona como projetada**
Com o VrHome patcheado instalado e o servidor local de teste ativo, o usuário abriu a tela de ambientes: o Home mostrou **"sem conexão com a internet"**.
* **O túnel funciona:** um `wget` (busybox do Magisk) feito pelo próprio aparelho chegou ao servidor (`GET /pa/graphql`). `adb reverse` ok.
* **O Home nunca chegou ao servidor:** zero requisições. No log, as 4 chamadas GraphQL do Home (`docid=2064695566976576`) terminam em **0–1 ms com `code=-1`**
  (`RCTVRNET: Request complete … code=-1` → `NetworkRequestError: Network failure, timeout, or request aborted`), **sem** nenhuma linha "Executing HTTP request".
  Ou seja, a camada **nativa** de rede do Home recusa o pedido **antes** de montá-lo. Trocar a URL no JS é, portanto, insuficiente.
  Hipótese **não verificada**: ausência de token de acesso (o JS registra `Fetching cubemap assets from network with null access token`) ou checagem de host/rede no nativo.
* Os serviços nativos da plataforma (OVRPlatform/CurlHttpClient) usam `https://graph.oculus.com` fixo (bloqueado no `/etc/hosts`): não passam pelo bundle.
* **Cache como alternativa (não resolvido):** a função do bundle em `Function<>15366` lê o cache por `AsyncStorage.getItem(<chave>)` (`VrShellEnvironmentDataCacheKey`), o que
  permitiria alimentar ambientes locais sem rede e sem patch. Bloqueio: o armazenamento do Home (`files/asynclocal/`) usa nomes de arquivo que **não** são o MD5 simples da chave
  (os 2 arquivos existentes não coincidem com o MD5 de `reduxPersist:library/settings`), então o nome do arquivo a criar é desconhecido; e o JS de debug não vai para o `logcat`.
* **Desfeito:** `adb uninstall com.oculus.vrshell.home` (Home volta a `/system/app/VrHome`), servidor de teste parado, `adb reverse` removido.

## Caminhos que sobram (nenhum iniciado)
1. Descobrir o esquema de nomes do `asynclocal` (ler o nativo `libhome.so`) e plantar o cache com o JSON de `home_cubemap_assets` apontando para `file://` locais.
2. Patch de bytecode Hermes em `initializeCubemapAssets` (ou `Function<>15360/15362`) para devolver uma lista literal sem chamar `RCTVRNET`.
3. Dar ao Home um token de acesso fictício (como o upstream já faz no Horizon) e então servir a query pelo endpoint local (retoma a L1).

---
## Teste L1 com HTTPS (2026-12-03): o Home conecta, mas rejeita o certificado
Build com base `https://127.0.0.1:8765/p` (24 chars) e servidor Node em TLS (autoassinado), com log de conexão TCP e de falha de handshake.
* **Com `http://` o Home nunca chegou a conectar; com `https://` ele conecta** (dezenas de conexões TCP). O `code=-1` em 0–1 ms da rodada anterior era **a biblioteca nativa recusando HTTP puro**.
* **Todos os handshakes foram recusados pelo cliente**: `ERR_SSL_TLSV1_ALERT_UNKNOWN_CA` (alerta TLS 48). O cliente nativo (libcurl 7.61.1 dentro do `libhome.so`) **valida o certificado**.
* Do aparelho, o `wget` do busybox (sem verificação) completou TLS 1.2 e recebeu `{"data":{}}`: o túnel `adb reverse` e o servidor estão corretos; o bloqueio é só a confiança.
* Hipótese **não verificada**: o libcurl do Home usa o repositório de CAs do sistema (`/system/etc/security/cacerts`, 53 certificados na imagem). Indícios: strings `SSL_CERT_DIR`/`SSL_CERT_FILE`, nenhum bundle de CAs embutido no APK, nenhum caminho de bundle no `libhome.so`.

## CA local restrita por nome (preparada; NÃO instalada em nenhum aparelho)
`tools/home/make-local-ca.sh` gera uma CA que só pode validar `127.0.0.1`/`::1`. Para instalá-la como confiável, ela entraria em `/system/etc/security/cacerts/b89dd6fe.0`
(hash antigo do OpenSSL, que o Android 7 usa), o que exige regravar o `system_b`.
* **Falha de desenho achada e corrigida pelo próprio teste:** a 1ª versão restringia só IPs. A RFC 5280 aplica restrições **por tipo de nome**, então DNS ficou livre e o OpenSSL aceitou um
  certificado para `graph.oculus.com` assinado por ela. Agora IP, DNS, e-mail e URI estão restritos (DNS/e-mail/URI só a `pacific-local.invalid`).
* Depois de corrigir, 6 certificados para outros nomes (`graph.oculus.com`, `google.com`, `localhost`, `8.8.8.8`, `192.168.0.10`, e-mail) são **todos rejeitados** (`permitted subtree violation`) e o de `127.0.0.1` valida.
* Efeito colateral encontrado: o OpenSSL trata um `CN` que parece hostname como nome DNS; por isso o `CN` do certificado do servidor é `pacific-local.invalid` (o endereço é casado pela SAN IP).
* **Limite do teste:** foi feito com o OpenSSL do WSL. O libcurl/OpenSSL do Home e a validação do Java do Android 7 **não** foram exercitados; supõe-se que respeitem name constraints (suportado em ambos), mas só se prova no aparelho.
* **Isto é uma mudança de segurança do aparelho** (adicionar uma CA ao armazenamento do sistema). Só será feita com confirmação explícita do usuário. A chave privada da CA fica em `work/home-local/ca/` (git-ignorado).

---
## ENCERRAMENTO (2026-12-03): o usuário deixou os ambientes de lado; tudo que foi montado para eles foi desfeito
* **CA local restrita:** foi gravada no `system_b` (`/system/etc/security/cacerts/b89dd6fe.0`, 4º flash) e **removida** em seguida (5º flash, imagem `a6307ee1…`):
  `ls` no aparelho → "No such file or directory". Nenhuma CA extra permanece no armazenamento do sistema. A chave privada da CA continua só em `work/home-local/ca/` (git-ignorado) e pode ser apagada.
* VrHome de teste desinstalado (Home volta a `/system/app/VrHome`), servidor de teste parado, `adb reverse` removido.
* **Último teste (HTTPS com a CA instalada) foi INVÁLIDO por defeito meu:** o túnel `adb reverse` estava vazio (o Home bateu numa porta fechada), então **não sabemos** se o Home aceitaria a CA. Fica em aberto.
* **Estado final do conhecimento:** o Home só fala HTTPS e valida certificados; a rota local exigiria uma CA confiável no sistema (restrita por nome, desenho validado na bancada) e um servidor HTTPS no próprio headset. Não concluído.
