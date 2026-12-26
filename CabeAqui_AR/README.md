# CabeAqui AR

Aplicativo Android nativo para visualizar móveis em ambientes usando realidade aumentada (AR).

## Primeira versão

- Cadastro de projetos, cômodos e dimensões, persistidos localmente no aparelho.
- Catálogo inicial de sofá, poltrona e mesa de centro com modelos glTF incluídos no app.
- Posicionamento por toque em uma superfície horizontal detectada pelo ARCore.
- Mover, girar e ajustar o tamanho dos modelos durante a visualização AR.
- Planta 2D manual, cadastro de móveis e verificação se cabem no cômodo.
- Exportação compartilhável de PDF com o desenho esquemático e as medidas dos cômodos.
- Sem contas, sincronização em nuvem ou cobrança.

Os modelos 3D do catálogo são formas simplificadas para validar o fluxo de AR, não produtos fotorrealistas. As posições dos móveis existem durante a sessão de câmera; o projeto guarda o catálogo e as dimensões, mas ainda não salva as coordenadas espaciais da composição. As medidas não são certificadas para construção e o traçado do PDF é esquemático, sem escala real.

O modo AR exige um aparelho compatível com ARCore, serviço Google Play Services for AR e permissão de câmera. A planta manual continua disponível sem AR.

## Stack

- Kotlin e Jetpack Compose
- SceneView 2.2.1 e ARCore
- SharedPreferences/JSON
- Android PDF API e FileProvider

## Build

Abra o projeto no Android Studio com JDK 17 e Android SDK Platform 35. Também é possível compilar com o wrapper incluído:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
