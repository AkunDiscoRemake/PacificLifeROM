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
