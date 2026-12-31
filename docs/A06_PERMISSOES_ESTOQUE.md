# Proposta: permissão para retirar materiais

Para aprovação. Nada foi implementado e nenhuma permissão mudou.

## Hoje

`/reino retirar` aceita qualquer membro, sem limite e sem registro. Na sonda, um membro comum tirou 20 das 40 toras. O tesouro já é diferente: só o soberano retira.

## Proposta

O servidor define o padrão. Cada soberano ajusta o próprio reino, sem usar `reinos.admin`.

```yaml
estoque:
  retirada:
    quem: membros        # membros (como hoje) | autorizados | soberano
    limite-por-dia: 0    # por membro e material; 0 = sem limite
    registrar: true      # nome, material, quantidade e hora
```

| Regra | Soberano | Autorizado | Membro | Fora do reino |
| --- | --- | --- | --- | --- |
| `membros` | sim | sim | sim | não |
| `autorizados` | sim | sim, com limite | não | não |
| `soberano` | sim | não | não | não |

* O padrão `membros` mantém o comportamento atual.
* Autorizados ficam no reino, por UUID, e perdem o acesso ao sair.
* O soberano não tem limite. Depositar continua livre.
* A checagem fica em um só ponto, usado pelo comando e pela futura tela.
* Abrir o baú com a mão é outra regra, da proteção de território. Limitar só o comando não fecha esse caminho.

## Decisões para Felipe e Miguel

1. O padrão continua `membros` ou passa a `autorizados`?
2. O limite entra na primeira versão?
3. O baú físico deve seguir a mesma regra?

A mudança toca `Comandos` (PR #50) e a persistência do reino. Deve esperar os dois.
