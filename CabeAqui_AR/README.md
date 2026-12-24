# CabeAqui AR

Aplicativo Android nativo para planejar ambientes domésticos com captura de medidas por ARCore e edição manual de plantas.

## Primeira versão

- Cadastro de vários projetos e cômodos, persistidos localmente no aparelho.
- Captura AR de dois pontos sobre um plano horizontal detectado; a distância é adicionada como parede e pode ser corrigida manualmente.
- Desenho manual disponível como alternativa em aparelhos sem ARCore ou sem permissão de câmera.
- Exportação compartilhável de PDF com o desenho esquemático e as medidas dos cômodos.
- Sem contas, sincronização em nuvem ou cobrança.

As medidas e o desenho são ferramentas de planejamento, não medições de construção certificadas. A captura AR requer aparelho compatível com ARCore, serviço ARCore instalado e permissão de câmera. O editor manual continua disponível quando qualquer requisito de AR não for atendido. O traçado do PDF é esquemático e não representa escala real.

## Stack

- Kotlin e Jetpack Compose
- ARCore
- SharedPreferences/JSON
- Android PDF API e FileProvider

## Build

Abra o projeto no Android Studio com JDK 17 e Android SDK Platform 35. Também é possível compilar com o wrapper incluído:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
