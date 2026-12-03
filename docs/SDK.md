# PacificLifeROM Developer SDK

**Status: COMPILED + 9 testes de unidade no PC. O exemplo está instalado no Go mas NÃO foi executado (headset sem uso).**

Para que serve: um app descobre **o que realmente existe neste aparelho** em vez de supor. Cada resposta traz a evidência.

## Uso
```java
PacificSdk.Runtime rt = PacificSdk.get(context);
if (rt.isAvailable(Feature.EMBEDDED_APP_WINDOWS)) { /* usar ActivityView */ } else { /* alternativa */ }
Log.i("app", rt.describe());      // relatório legível de todos os recursos
```
Dependência: `implementation project(":pacific-sdk")` (traz o `pacific-core`).

## Os recursos e o que cada um significa
| Recurso | Maturidade (nossa evidência) | Disponível quando… |
|---|---|---|
| `NATIVE_3DOF` | IMPLEMENTED (é do firmware, não nosso) | codinome `pacific` **e** `com.oculus.vrshell` instalado (o nome do modelo sozinho não basta) |
| `ANDROID_MULTI_WINDOW` | IMPLEMENTED (do Android) | `hasSystemFeature(freeform_window_management)`. **No Go stock é falso** (medido) |
| `EMBEDDED_APP_WINDOWS` | EXPERIMENTAL | `android.app.ActivityView` existe **e** `MANAGE_ACTIVITY_STACKS` concedida (só app em `/system/priv-app`) |
| `COMPANION_HAND_TRACKING` | EXPERIMENTAL | celular conectado com dados frescos. **Hoje nunca**: o protocolo existe, o transporte e o app do celular não |
| `COMPANION_6DOF` | BLOCKED | nunca: a pose do celular não é a pose do headset |
| `FLOATING_HOME_PANELS` | BLOCKED | nunca: o VrShell só liga painéis que conhece pelo nome (medido) |
| `LOCAL_HOME_ENVIRONMENTS` | BLOCKED | nunca (parado) |

**Maturidade ≠ disponibilidade.** Maturidade é a nossa evidência sobre o recurso (`FeatureStatus`); disponibilidade é a resposta para *este* processo neste aparelho.
Um app comum (como o exemplo) lê `EMBEDDED_APP_WINDOWS = UNAVAILABLE`: é a verdade para ele.

## Garantias (cada uma tem teste)
* Recurso BLOCKED **nunca** aparece como disponível, nem se a sonda disser o contrário (`guard`; testado diretamente e por mutação: sem o `guard` o teste falha).
* Toda resposta tem evidência não vazia. Todo recurso é avaliado.
* Companheiro `STALE` ou `DISCONNECTED` ⇒ indisponível: o app deve usar só o tracking nativo.

## Arquivos
`pacific-sdk/…/{Feature,FeatureInfo,FeatureEvaluator,Probe,AndroidProbe,PacificSdk}.java` · testes: `FeatureEvaluatorTest` (sonda falsa, roda no PC) · exemplo: `pacific-sdk-sample`.
A lógica de decisão é pura (`FeatureEvaluator` + `Probe`); só `AndroidProbe` toca o Android.

## O que o SDK NÃO tem (não prometido)
Abstração de entrada do controle original, UI espacial, empacotamento/depuração dedicados, APIs de mãos/6DoF funcionais e plugins. O que existe é a descoberta de recursos.
