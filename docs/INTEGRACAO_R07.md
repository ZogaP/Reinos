# Integração R0.6 + R0.7 + A07.2

Branch `integracao/r06-r07-a072`, a partir da main `2a076bc`. Serve para revisar e testar o conjunto. **Nada foi instalado.**

## O que entra

| PR | Commit | Conteúdo |
| --- | --- | --- |
| #61 | `12eabf3` | Marcadores de construção fabricáveis |
| #62 | `a2cb349` | Fundação simples e vistoria de casas |
| #63 | `45de816` | Leitos fixos e descanso |
| #64 | `432f6db` | Construtor mais rápido por nível |
| #65 | `0e30616` | Medição de um dia de trabalho e contratos da R0.7 |
| #44 | `933f0a1` | Efeitos dos poderes |
| #66 | `0fa5642` | Confirmação de guerra e fim de aliança |
| #67 | `c0b297d` | Sons |
| #69 | `170a041` | Menus de cidadãos e residências |
| #59 | `537e5e6` | Marcadores visuais em cinco níveis |
| #60 | `788927b` | Insígnias e auditorias |
| #68 | `9883ee1` | Decoração |
| Testes | `fix/testes-instaveis` | Causa dos cenários `tridente` e `carga-mista`, em [TESTES_INSTAVEIS.md](TESTES_INSTAVEIS.md) |

## Resultado

| Verificação | Integração | Ensaio com a A08 |
| --- | --- | --- |
| CI do fork | 27 de 27 | 28 de 28 |
| JUnit do Reinos | 172 | 181 |
| Atualizar e desfazer, partindo do JAR instalado | aprovado, 6 cidadãos e 80 armas preservados | aprovado |
| Cliente Minecraft | não feito | não feito |

A ordem da tabela de PRs é a ordem dos merges. A A08 fica fora e tem ensaio próprio em `ensaio/a08`.

## Conflitos resolvidos

- `ReinosPlugin.onDisable`: ficam as duas limpezas, símbolos e receitas dos marcadores.
- `CargaCoreHomologacao`: a rotina de um dia do #65 roda só durante a medição. A espera pela primeira colheita vem depois e não entra nos números.
- `rodar-sonda.sh` e a matriz do CI: ficam todos os cenários, mais `marcadores-huts` e `construtor-nivel`, que existiam sem rodar no GitHub.
- `atualizacao` no CI: partia do JAR `e00cf32`. Agora parte de `ecb13d2`, que é o instalado hoje.
- `REINOS-pack.zip`: nunca se resolve à mão. Fica um dos lados e os scripts rodam de novo.

## Packs

| Pack | Arquivo | Instalado | Integração |
| --- | --- | --- | --- |
| Reinos | `src/main/resources/REINOS-pack.zip` | `ad5eeef6f2fe4cf48cd147302168c3e7d9abcce0` | `777961e0eaca517333b00f65fa3bad6c25fb90b9` |
| Mundo | `mundo/src/main/resources/mundo-pack.zip` | `cce15f831352f14ab613a1f4ab0893a4d4d8d48e` | `c2db7a13b1ed3f7992a5e903fb96033dc5ec9951` |

**Os dois mudam.** Na R0.5 + A06 só o do Reinos mudou. Na próxima instalação, trocar `url` e `sha1` em `plugins/Reinos/config.yml` e em `plugins/ReinosMundo/config.yml`.

A ordem dos scripts altera o SHA-1, então é sempre esta, com `--aplicar`:

```
python scripts/interface_a06.py
python scripts/marcadores_a07.py
python scripts/sons_a07.py
python scripts/decoracao_a07.py
```

No ensaio com a A08, os SHA-1 são `8fa847741897d9e39f43fb22e13315ac21e5dfd1` (Reinos) e `62702624f4475c65b3495cfdbe4c5cf304a6e63e` (Mundo).

Na A08 entram `equipamentos_a08.py` e `brasoes_a08.py` depois dos sons, e `reserva_a08.py` depois da decoração.

## Antes de instalar

1. PRs revisados e na main, na ordem da tabela. Conferir que os dois SHA-1 da main são os daqui. Se um PR mudou, refazer esta página.
2. Release nova com `scripts/montar_release.sh`, que confere se o pack de dentro de cada JAR é o mesmo da URL.
3. [Roteiro no cliente](HOMOLOGACAO_CLIENTE_R07.md) feito por Felipe e Miguel no servidor de teste.
4. Autorização de Felipe para essa release.

O passo a passo do servidor continua em [INSTALACAO_R05_A06.md](INSTALACAO_R05_A06.md), com os commits, tamanhos e SHA-1 da release nova.
