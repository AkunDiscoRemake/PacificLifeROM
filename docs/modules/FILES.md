# Pacific Files — gerenciador de arquivos

Status: **COMPILED + 18 testes no host + autoteste no Oculus Go real (14 verificações) + telas renderizadas no aparelho**. Uso com controle dentro do headset: **não testado**.

## Recursos
* Barra lateral com locais (Armazenamento, Download, Pictures, Movies, Music, Oculus, Lixeira) e uso do armazenamento.
* Lista com ícone por tipo, miniatura de imagens (decodificação reduzida em segundo plano), tamanho e data; ordenação por nome (ordem natural: `arq2` antes de `arq10`), tamanho, data e tipo, crescente/decrescente; pastas sempre primeiro; mostrar ocultos.
* Seleção (botão "Selecionar" ou toque longo), selecionar todos, copiar, mover, excluir, renomear, informações (tamanho total e nº de itens, calculados em segundo plano), nova pasta.
* Operações longas em segundo plano com progresso e **Cancelar**.
* APK abre nos detalhes do Pacific Sideload (assinante, compatibilidade); outros tipos via `ACTION_VIEW` com MIME exato.

## Regras de segurança (cobertas por testes)
* **Nunca sobrescreve**: nome em conflito vira `nome (2).ext`.
* Excluir **move para a lixeira** (`/sdcard/.PacificTrash`, mesmo volume, com a origem anotada); restaurar volta ao lugar de origem (ou nome livre). Só "Apagar"/"Esvaziar" apagam de verdade, com confirmação.
* Recusa copiar/mover pasta para dentro de si mesma. (Este teste achou um bug real: a comparação de caminho usava `/` e no Windows copiava a pasta para dentro de si em laço infinito; agora usa `File.separator`.)
* Links simbólicos nunca são seguidos (copiar ignora; apagar remove só o link). Cópia cancelada ou falha não deixa arquivo truncado. Cópia confere o tamanho final. Mover entre volumes copia e só apaga a origem após cópia limpa.
* Navegação e escrita ficam dentro do armazenamento interno; fora disso é somente leitura.
* `targetSdk 22`: a permissão de armazenamento é concedida na instalação (não existe diálogo de permissão utilizável no VR; confirmado: `granted=true`).

## Verificação
* `FilesTest` (18): nomes, validação, cópia recursiva, não sobrescrever, pasta em si mesma, cópia cancelada, mover, renomear, lixeira (ida e volta, nomes iguais), ordenação natural, tipos, formatação.
* `FilesSelfTest` no Go: `adb shell am instrument -w org.pacificlife.files/.FilesSelfTest` → copiar, não sobrescrever, mover, renomear, lixeira/restaurar, esvaziar: tudo PASS. **Limite:** criar link simbólico no `/sdcard` não é permitido pelo sistema do aparelho, então a verificação de symlink só roda no host.
* Telas: `adb shell am instrument -w org.pacificlife.files/.FilesPreview` (capturas em `docs/assets/ui/files_*`).

## Limites honestos
* Digitar nome (renomear/nova pasta) usa o diálogo padrão do Android; **não sei se o teclado aparece no painel VR do Go**. Se não aparecer, "Nova pasta"/"Renomear" ficam inutilizáveis até termos um teclado próprio.
* Sem compactar/extrair zip, sem busca recursiva, sem grade de miniaturas, sem cartão SD (o Go não tem).
* Miniaturas: lógica escrita, **não vi na tela** (a prévia usa arquivos sintéticos).
