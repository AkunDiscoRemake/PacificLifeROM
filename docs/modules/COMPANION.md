# Pacific XR Companion: protocolo (somente o protocolo)

**Status: COMPILED + 28 testes de unidade no PC. NÃO existem o app do celular, o transporte de rede (descoberta, sockets) nem a integração com o MediaPipe.
Nada disto foi executado entre um celular e o Go.**

O que existe (pacote `org.pacificlife.core.companion`, Java puro, mínimo API 25):
| Peça | Função | Teste |
|---|---|---|
| `Pbkdf2` | PBKDF2-HMAC-SHA256 à mão (o nativo só existe no Android 8+) | 3 vetores calculados com Python `hashlib` (2 são do RFC 7914) |
| `Pairing` | pareamento por código de 8 dígitos mostrado no headset: chave = PBKDF2(código, rótulo\|nonceH\|nonceP); prova HMAC com papel (`H`/`P`) | mesma chave nos dois lados; código errado falha; prova não pode ser refletida com o papel oposto; nonces diferentes ⇒ chaves diferentes |
| `Frame` | quadro autenticado: magia `PLC1`, tipo, seq, comprimento, payload, HMAC-SHA256 | adulteração de payload/cabeçalho, chave errada, replay, seq menor, quadro forjado **não consome** números de sequência, magia ruim, truncado, comprimento absurdo recusado **antes** de alocar |
| `HandFrame` | até 2 mãos × 21 pontos (layout do MediaPipe Hand Landmarker), lado, score, timestamp do celular | ida e volta; sem mãos; contagem inválida, NaN, truncado, comprimento errado |
| `ReconnectPolicy` | backoff exponencial com jitter, teto e reset | valores exatos sem jitter; jitter dentro da faixa |
| `TrackingFreshness` | decide se dados do celular podem ser usados; `NEVER`/`STALE` ⇒ **usar só o tracking nativo** | queda e retorno do celular |
| `ClockSync` | offset entre os relógios (estilo NTP), mantém a amostra de menor RTT | recupera um offset conhecido; descarta amostra enviesada; ignora amostras impossíveis |

As provas de que os testes não são vazios: quebrei de propósito o laço do PBKDF2 e a ordem "autenticar antes de aceitar a sequência": os testes de vetor e de replay/forjado falharam.

## Limites reais (não esconder)
1. **O código de 8 dígitos não resiste a quem GRAVA a troca na rede.** Dá para testar os 10⁸ códigos offline; o PBKDF2 (20 000 iterações) só encarece. Serve contra conexões acidentais/casuais numa rede confiável, não contra um espião ativo. Melhorar: trocar, após o 1º pareamento, uma chave longa aleatória.
2. Os quadros são **autenticados, não cifrados**: os pontos da mão são visíveis na rede local.
3. As coordenadas do `HandFrame` são do **ponto de vista da câmera do celular**, não do espaço do headset. Convertê-las exige calibração câmera→headset que **não existe**.
4. `ClockSync` é exato só com atraso simétrico; com Wi-Fi assimétrico o erro pode chegar a RTT/2 (o código expõe esse limite em `maxErrorNanos`).
5. **6DoF via celular não está implementado e não equivale à pose do headset** (a posição do celular não é a do headset sem montagem rígida e calibração).
6. Se o celular cair, o Go segue com o 3DoF nativo: garantido pela regra de `TrackingFreshness`, mas só **no nível lógico**: não há conexão real para cair.

## Falta (nada disto existe)
App Android do celular; MediaPipe Hand Landmarker (e o baixar do modelo `.task`); descoberta (NSD/mDNS) e sockets; tela de pareamento no headset; integração com o SDK (`CompanionState` hoje é sempre `NONE`).
