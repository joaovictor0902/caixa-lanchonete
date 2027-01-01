# Wilson Lanches (Android PDV Offline)

Aplicativo Android nativo (Kotlin + Jetpack Compose Material 3 + Room SQLite) **offline-first** para o caixa do **Wilson Lanches**, com operação local completa (sem fotos nos produtos — apenas número, nome, ingredientes e valor em `R$`) e **verificação/atualização direta dentro do aplicativo** quando houver internet.

## Download do APK (v1.9.0)

- **Download direto:** [CaixaLanchonete.apk](https://github.com/joaovictor0902/caixa-lanchonete/raw/main/releases/CaixaLanchonete.apk)
- **Página da Release:** [v1.9.0](https://github.com/joaovictor0902/caixa-lanchonete/releases/tag/v1.9.0)
- **Tamanho:** 1,6 MB (`1.631.145` bytes — otimizado com R8)
- **SHA-256:** `86194143f08bd5a09b370685162d4f606a56ede0cd9aca0499da75ef9d045775`
- **Versão:** `1.9.0` (`versionCode = 10`) — mantém o mesmo certificado de assinatura das versões `1.0.0` a `1.8.0` e migração Room segura (`MIGRATION_4_5`), preservando 100% dos preços editados, produtos ativos/inativos e vendas salvas ao atualizar por cima.

### Como instalar / atualizar no celular Android (7.0+)
- **Quem já está na `v1.1.0` a `v1.8.0`:** basta abrir o aplicativo com internet e confirmar **`Atualizar agora`** no aviso automático na tela inicial (ou tocar em **`v1.8.0 • Atualizar`** no topo do Caixa).
- **Instalação manual:** baixe o arquivo `CaixaLanchonete.apk` pelo link acima, abra no gerenciador de arquivos e permita a instalação desta fonte se o Android solicitar.

---

## Novidades da v1.9.0

- **Produtos iguais sempre agrupados (`ex.: 3x X Tudo`):** ao tocar várias vezes no mesmo lanche ou bebida (ou ao combinar itens com exatamente os mesmos adicionais), a comanda, o fechamento e a aba **Vendas** (incluindo pedidos antigos) agrupam tudo automaticamente em uma única linha com a quantidade somada. Se você usar a faixa rápida de adicionais em um item com quantidade maior que 1, ele separa apenas 1 unidade para receber o adicional mantendo o restante agrupado.
- **Tudo separado 1 a 1 ao pagar parcialmente:** ao abrir **`Dividir / Parcial`** (no Caixa) ou **`+ Pagar Parcial`** (na aba Vendas), a lista de **Itens separados** já abre automaticamente mostrando cada unidade separada (`1x 16 - X Tudo (1/3)`, `(2/3)`, `(3/3)`) com seus adicionais individuais corretos.
- **Itens pagos marcados e salvos:** ao pagar um ou mais itens na divisão, eles ficam destacados em verde, riscados e com selo **`Pago`** (com contador **`Pagos: X/Y • Faltam: Z`**) — e essa marcação fica **salva no banco (`MIGRATION_4_5`)**, então mesmo fechando o pedido e voltando depois em **`+ Pagar Parcial`** ou **`Alterar pedido`**, tudo o que já foi pago continua marcado.

## Novidades da v1.8.0

- **Calculadora embutida no pagamento em Dinheiro:** sempre que **`Dinheiro`** for selecionado (no fechamento normal/adiantado, na divisão de conta no Caixa, no popup de quitar pedido e no pagamento parcial da aba Vendas), uma calculadora abre logo abaixo para ir somando as notas e moedas entregues (ex.: `50 + 10 + 2 = R$ 62,00`), com atalhos rápidos (`+2`, `+5`, `+10`, `+20`, `+50`, `+100`, `+200`, `Exato`), teclado numérico com **`+ Somar`** e cálculo ao vivo do **troco a devolver** ou valor que falta.
- **Pedidos pendentes sempre no topo:** na aba **Vendas**, pedidos **`PENDENTE`** e **`PARCIAL`** ficam automaticamente fixados no topo da lista (do mais recente para o mais antigo), seguidos pelos pedidos já pagos.
- **Preservação total de dados:** banco Room v4 e cardápio inalterados — 100% dos seus preços editados, produtos ativos/inativos e vendas continuam preservados.

## Novidades da v1.7.0

- **Alterar pedidos já finalizados, parciais ou pendentes:** ao expandir qualquer pedido na aba **Vendas**, toque no novo botão **`Alterar pedido`** para carregá-lo no **Caixa** com todos os itens, adicionais, nome e forma/situação de pagamento.
- **Edição segura com comparativo:** ao clicar em **`Salvar`**, o painel exibe o **valor anterior**, o novo **TOTAL** e a diferença (acréscimo ou redução). Se um pedido já pago tiver acréscimo, há um atalho de 1 toque para manter o valor antigo pago e deixar apenas a diferença pendente.
- **Mesmo número do pedido:** a atualização é feita no próprio `#número` (mantendo data/hora e histórico). Banco Room v4 e cardápio inalterados — 100% dos seus preços editados continuam preservados.

## Novidades da v1.6.0

- **Nome opcional nos pedidos (`ex.: Pedido #4 (família)`):** defina ou edite o nome pelo chip **`+ Nome`** na comanda do **Caixa**, no campo **`Nome do pedido (opcional)`** ao finalizar/dividir ou no botão **`Adicionar nome` / `Editar nome`** ao expandir o pedido na aba **Vendas**.
- **Exibição em toda a aba Vendas:** o título **`Pedido #4 (família)`** aparece no card recolhido e em todos os diálogos (quitar, pagamento em dinheiro/troco, pagar parcial e estornar).
- **Preservação total de dados:** migração Room segura (`MIGRATION_3_4`) mantém 100% dos seus preços editados, produtos ativos/inativos e vendas salvas.

## Novidades da v1.5.0

- **Popup de dinheiro e troco ao quitar pedidos em aberto:** na aba **Vendas**, ao tocar em **`Quitar`** e escolher **`Dinheiro`**, abre um popup mostrando o valor a cobrar (ou valor restante em pedidos parciais), campo para digitar o **valor pago em dinheiro**, atalhos rápidos (`Exato`, notas maiores) e cálculo imediato do **troco a devolver** antes de confirmar.
- **Preservação total de dados:** banco Room v3 e cardápio inalterados — mantém 100% dos seus preços editados, produtos ativos/inativos e vendas salvas.

## Novidades da v1.4.0

- **Tela de Vendas simplificada por pedido:** a lista compacta de pedidos agora aparece logo abaixo do resumo, exibindo inicialmente apenas o número do pedido (**`Pedido #...`**), horário, quantidade de itens, badge de status, valor total e seta para expandir — sem poluir a tela com os produtos abertos.
- **Produtos e ações sob demanda:** ao tocar em um pedido, ele expande para revelar os produtos e adicionais, forma de pagamento, barra de progresso/pagamentos registrados (quando houver), botões **`+ Pagar Parcial`** / **`Quitar`** e **`Estornar pedido`**.
- **Contagem geral recolhida por padrão:** a seção **`Contagem geral por produto`** fica recolhida abaixo dos pedidos com o total de unidades vendidas, expandindo as listas por **Lanches**, **Bebidas** e **Adicionais** apenas ao tocar.
- **Preservação total de dados:** banco Room v3 inalterado — mantém 100% dos seus preços editados, produtos ativos/inativos e vendas salvas.

## Novidades da v1.3.0

- **Dividir a Conta e Pagamento Parcial na mesma comanda** diretamente pelo botão **`Dividir`** na barra do carrinho ou pela opção **`Dividir / Parcial`** no fechamento.
- **Três modos para calcular cada parte:** divisão igual por número de pessoas (`2` a `20`, com ajuste automático do restante), seleção **por itens consumidos** (unidade por unidade) ou **valor livre**, além de atalho **`Restante`**, identificação opcional (`Pessoa N`) e calculadora de **troco** para dinheiro.
- **Pagamentos parciais persistidos na aba Vendas:** pedidos em aberto mostram barra de progresso, badge **`PARCIAL • FALTA ...`**, lista de **`Pagamentos registrados`** e botões **`+ Pagar Parcial`** e **`Quitar`**.
- **Resumo financeiro atualizado:** faixa **Recebido / Falta receber** e relatório compartilhável (WhatsApp) passam a contabilizar corretamente valores já recebidos em pedidos parciais e o saldo restante até quitar.

## Novidades da v1.2.0

- **Nome atualizado para `Wilson Lanches`** no ícone do celular, cabeçalho do caixa, diálogos e relatório compartilhável.
- **Todas as Bebidas e Sucos do cardápio** (40 itens):
  - **27 ativos:** refrigerantes/águas (`Coca 2L`, `1L`, `600ml`, `290ml`, `Lata`, `Guaraná Antarctica Lata`, `Garoto 2L`, `Tubaína 600ml`, `Água Mineral`, `Água c/ Gás`, `Fanta Lata`, `Sprite Lata`, `Schweppes Lata`) e 14 sucos 500ml com água (`R$ 10,00`) e com leite (`R$ 15,00`).
  - **13 inativos** (marcados com `—` na foto): `Pepsi Twist 2L`/`Lata`, `Guaraná Antarctica 2L`, `Soda Lata`, `Água Tônica Lata`, `Kuat Lata` e os 7 sucos com água `700ml`.
- **Lanches Doces (29 a 32)** cadastrados como inativos para ativar e precificar quando desejar (`Chocolate Preto`, `Chocolate Branco`, `Sensação`, `Prestígio`).
- **Botão explícito de `Inativar` / `Ativar` produtos** + barra de busca na aba **Cardápio** e filtro rápido **`Lanches | Bebidas | Todos`** no **Caixa**.
- **Contagem separada de Bebidas Vendidas** na aba **Vendas** e no resumo compartilhado (WhatsApp).

---

## Funcionalidades (3 abas)

### 1. Caixa
- Busca rápida por número (ex.: `15`), nome do lanche (ex.: `bacon`) ou bebida (ex.: `coca`, `suco`).
- Filtros rápidos **`Lanches`**, **`Bebidas`** e **`Todos`**.
- Controles **`- qty +`** direto no card (com seletor **"Remover qual ...?"** se houver variações com adicionais diferentes) e botão **`Remover`** na faixa rápida de adicionais.
- Adicionais rápidos (1 toque para o último lanche) ou botão **`+ Adicional`** em cada lanche da comanda (oculto automaticamente nas bebidas).
- Botão **`Dividir`** na barra do carrinho e fechamento em grade 2×2 (**`Pago agora`**, **`Dividir / Parcial`**, **`Pago adiantado`**, **`Pendente`**), com divisão igual, seleção por itens consumidos, valor livre e calculadora opcional de **troco**.
- Verificação automática e manual de atualizações no cabeçalho (**`v1.9.0 • Atualizar`**).

### 2. Vendas
- Filtro por período: **Hoje**, **Ontem** ou **Tudo**.
- Resumo compacto com **Faturamento**, **Pedidos**, **Lanches**, **Bebidas** e **Adicionais**, além da faixa **Recebido vs Falta receber** (incluindo valores parciais).
- Lista compacta de **Pedidos** logo abaixo do resumo com cards recolhidos por padrão (**`Pedido #...`**, horário, quantidade de itens, badge de status **`PAGO`**, **`PAGO (Nx DIVIDIDO)`**, **`PAGO ADIANTADO`**, **`PARCIAL • FALTA ...`** ou **`PENDENTE`** e valor total); ao tocar, expande os produtos e adicionais do pedido, forma de pagamento, barra de progresso/lista de **`Pagamentos registrados`**, botões **`+ Pagar Parcial`** / **`Quitar`** nos pedidos em aberto e **`Estornar pedido`**.
- Seção **`Contagem geral por produto`** recolhida por padrão abaixo dos pedidos, expandindo sob demanda a contagem detalhada por **Lanche**, **Bebida** e **Adicional**.
- Compartilhamento do resumo completo (WhatsApp) e opção de zerar o período com confirmação dupla.

### 3. Cardápio
- Busca rápida em todos os produtos (ativos e inativos) e filtros **`Lanches`**, **`Bebidas`**, **`Adicionais`** e **`Inativos`**.
- **32 lanches** (`01`–`17` e `26`–`28` ativos; `18`–`25` e `29`–`32` inativos).
- **40 bebidas e sucos** (27 ativos + 13 inativos).
- **11 adicionais** (`R$ 5,00` cada, todos editáveis).
- Botão visível **`Inativar`** / **`Ativar`** (além da chave Switch), edição de preço/dados, criação de novos itens e restauração do cardápio padrão com confirmação.

---

## Como compilar localmente

Requisitos: JDK 17+, Android SDK (`platforms/android-35` e `build-tools/35.0.0`) e Gradle 8.8+.

```bash
# Testes unitários
gradle testDebugUnitTest

# APK Release (usa debug keystore se keystore.properties não existir)
gradle assembleRelease
```

Para assinar com seu próprio keystore release, crie um arquivo `keystore.properties` na raiz (ignorado pelo Git):

```properties
storeFile=keystore/release.jks
storePassword=SUA_SENHA
keyAlias=SEU_ALIAS
keyPassword=SUA_SENHA_DA_CHAVE
```
