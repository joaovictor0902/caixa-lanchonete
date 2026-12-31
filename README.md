# Caixa Lanchonete (Android PDV Offline)

Aplicativo Android nativo (Kotlin + Jetpack Compose Material 3 + Room SQLite) **100% offline/local** para caixa de lanchonete, sem necessidade de internet e sem fotos nos produtos — apenas número, nome, ingredientes e valor em `R$`.

## Download do APK (v1.0.0)

- **Download direto:** [CaixaLanchonete.apk](https://github.com/joaovictor0902/caixa-lanchonete/releases/download/v1.0.0/CaixaLanchonete.apk)
- **Página da Release:** [v1.0.0](https://github.com/joaovictor0902/caixa-lanchonete/releases/tag/v1.0.0)
- **Tamanho:** 1,4 MB (`1.499.307` bytes — otimizado com R8)
- **SHA-256:** `68466677f992e55cb55f492899aa596f5439135153e5a6de79941a4706c87669`

### Como instalar no celular Android (7.0+)
1. Baixe o arquivo `CaixaLanchonete.apk` pelo link acima.
2. Abra o arquivo baixado no gerenciador de arquivos do aparelho.
3. Se o Android solicitar permissão, toque em **Configurações → Permitir desta fonte** e confirme a instalação.

---

## Funcionalidades (3 abas)

### 1. Caixa
- Busca rápida por número (ex.: `15`) ou nome (ex.: `bacon`).
- Toque em qualquer lanche para adicioná-lo imediatamente ao pedido e ver o **Valor Total** na barra fixa inferior.
- Adicionais rápidos (1 toque para o último lanche) ou botão **+ Adicional** em cada item da comanda, discriminando:
  - Valor base do lanche (ex.: `15 - X Bacon` — `R$ 28,00`)
  - Valor de cada adicional (ex.: `+ 1x Adicional Ovo` — `R$ 5,00`)
  - Subtotal do lanche (`R$ 33,00`) e total completo do pedido.
- Fechamento com seleção rápida de pagamento (`Dinheiro`, `PIX`, `Cartão`) e calculadora opcional de **troco**.

### 2. Vendas
- Filtro por período: **Hoje**, **Ontem** ou **Tudo**.
- Resumo de faturamento total, **total de lanches vendidos (un.)**, adicionais vendidos e número de pedidos.
- Contagem detalhada por lanche e por adicional vendidos.
- Histórico completo com opção de estornar/excluir pedido, compartilhar resumo em texto (WhatsApp) e zerar o período com confirmação dupla.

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
