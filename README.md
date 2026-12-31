# Caixa Lanchonete (Android PDV Offline)

Aplicativo Android nativo (Kotlin + Jetpack Compose Material 3 + Room SQLite) **offline-first** para caixa de lanchonete, com operação local completa (sem fotos nos produtos — apenas número, nome, ingredientes e valor em `R$`) e **verificação/atualização direta dentro do aplicativo** quando houver internet.

## Download do APK (v1.1.0)

- **Download direto:** [CaixaLanchonete.apk](https://github.com/joaovictor0902/caixa-lanchonete/raw/main/releases/CaixaLanchonete.apk)
- **Página da Release:** [v1.1.0](https://github.com/joaovictor0902/caixa-lanchonete/releases/tag/v1.1.0)
- **Tamanho:** 1,5 MB (`1.549.223` bytes — otimizado com R8)
- **SHA-256:** `3391a98ca6fd2620aa5c71682e795cb5d00283b1855b7797d0359959b6b3b62c`
- **Versão:** `1.1.0` (`versionCode = 2`) — mantém o mesmo certificado de assinatura da `v1.0.0`, preservando todas as vendas e preços ao atualizar por cima.

### Como instalar / atualizar no celular Android (7.0+)
1. Se já possui a `v1.0.0`, baixe e instale a `v1.1.0` por cima (seus dados são mantidos).
2. Abra o arquivo baixado no gerenciador de arquivos do aparelho.
3. Se o Android solicitar permissão, toque em **Configurações → Permitir desta fonte** e confirme a instalação.
4. A partir da `v1.1.0`, o próprio app verifica novas versões ao abrir (ou pelo botão **`v1.1.0 • Atualizar`** no cabeçalho) e baixa/instala diretamente pelo aplicativo.

---

## Novidades da v1.1.0

- **Remoção rápida de item específico:** controles **`- qty +`** direto no card do lanche (com diálogo **"Remover qual ...?"** quando houver múltiplas linhas com adicionais diferentes) e botão **`Remover`** na faixa rápida de adicionais.
- **Pagamento adiantado e pedidos pendentes:** opção **`Marcar como Pago (Adiantado)`** direto na comanda e escolha da situação no fechamento (**`Pago agora`**, **`Pago adiantado`** ou **`Pendente`**), além de resumo **Recebido vs Pendente** e botão **`Marcar como Pago`** no histórico de **Vendas**.
- **Atualização direta no aplicativo:** verificação automática ao abrir (via `releases/version.json`), download HTTPS com progresso e instalação via `FileProvider`.

---

## Funcionalidades (3 abas)

### 1. Caixa
- Busca rápida por número (ex.: `15`) ou nome (ex.: `bacon`).
- Toque em qualquer lanche para adicioná-lo imediatamente ao pedido, ajuste com **`- qty +`** direto no card (escolhendo qual variação remover se houver adicionais diferentes) e veja o **Valor Total** na barra fixa inferior.
- Adicionais rápidos (1 toque para o último lanche, com botão rápido **`Remover`** na faixa) ou botão **+ Adicional** em cada item da comanda, discriminando:
  - Valor base do lanche (ex.: `15 - X Bacon` — `R$ 28,00`)
  - Valor de cada adicional (ex.: `+ 1x Adicional Ovo` — `R$ 5,00`)
  - Subtotal do lanche (`R$ 33,00`) e total completo do pedido.
- Marcação rápida **`Marcar como Pago (Adiantado)`** na comanda com seleção de **`PIX`**, **`Dinheiro`** ou **`Cartão`**.
- Fechamento com situação (**`Pago agora`**, **`Pago adiantado`**, **`Pendente`**), forma de pagamento (`Dinheiro`, `PIX`, `Cartão`) e calculadora opcional de **troco**.
- Verificação manual e aviso de atualização direto no cabeçalho (`v1.1.0 • Atualizar`).

### 2. Vendas
- Filtro por período: **Hoje**, **Ontem** ou **Tudo**.
- Resumo de faturamento total, **total de lanches vendidos (un.)**, adicionais vendidos e número de pedidos, além de faixa **Recebido vs Pendente** (incluindo contagem de pedidos pagos adiantados).
- Contagem detalhada por lanche e por adicional vendidos.
- Histórico completo com badges **`PAGO`**, **`PAGO ADIANTADO`** e **`PENDENTE`**, ação **`Marcar como Pago`** nos pedidos pendentes, estorno/exclusão de pedido, compartilhamento do resumo em texto (WhatsApp) e opção de zerar o período com confirmação dupla.

### 3. Cardápio
- **Lanches 01–17 e 26–28** pré-cadastrados ativos com os valores do cardápio.
- **Lanches 18–25** (Filé Mignon e X Burguer Recheado I) salvos na aba **Inativos**, prontos para definir preço e ativar quando desejar.
- **11 adicionais** (`Ovo`, `Bacon`, `Calabresa`, `Hambúrguer`, `Salsicha`, `Presunto`, `Mussarela`, `Batata Palha`, `Frango`, `Milho` e `Catupiry`) cadastrados inicialmente a `R$ 5,00`, todos editáveis.
- Criação de novos itens e restauração do cardápio padrão com confirmação.

---

## Como compilar localmente

Requisitos: JDK 17+, Android SDK (`platforms/android-35` e `build-tools/35.0.0`) e Gradle 8.8+.

```bash
# Testes unitários
gradle testDebugUnitTest

# APK Debug
gradle assembleDebug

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
