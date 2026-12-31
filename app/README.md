# Rec. Cap

**Rec. Cap** é um aplicativo Android avançado de gravação de tela de alta precisão desenvolvido em Kotlin e Jetpack Compose, com design refinado em tons pastel Citrus Breeze (Verde & Laranja).

## 🚀 Funcionalidades Principais

- **Gravação de Tela Nativa**: Utiliza `MediaProjection` e codificação por hardware (`MediaCodec`) com suporte a múltiplos codecs (AVC/H.264, HEVC/H.265, VP9, AV1).
- **Áudio Flexível**: Suporte a gravação sem áudio, microfone, áudio interno (Android 10+) e gravação simultânea de áudio interno + microfone com mixagem em tempo real e fallback silencioso inteligente.
- **Perfil de Configuração de Captura**: Ajuste de taxa de quadros (FPS), resolução, bitrate automático ou manual, orientação e taxa de amostragem de áudio.
- **Ferramentas de Desenho na Tela**: Desenhe setas, retângulos, círculos e linhas diretamente sobre a tela durante a gravação com suporte a borracha e paleta de cores.
- **Controles Privilegiados**: Integração com **Shizuku**, **Dhizuku** e **Root** para automação de toques na tela, modo imersivo e áudio interno aprimorado.
- **Biblioteca de Gravações**: Gerencie, reproduza, compartilhe e exclua vídeos salvos com exibição de duração e tamanho.
- **Localização Multilíngue**: Suporte completo a 12 idiomas, incluindo Português (Brasil).

## 🛠️ Tecnologias Utilizadas

- **Kotlin** & **Jetpack Compose** (Material Design 3)
- **Architecture**: MVVM (`ViewModel` + `StateFlow`)
- **OpenGL ES 2.0**: Ponte gráfica de renderização para redimensionamento e letterboxing de quadros em tempo real
- **GitHub Actions**: Pipeline CI/CD para compilação automática e testes unitários

## 📦 Como Compilar

Certifique-se de ter o Android Studio Hedgehog ou superior instalado com o JDK 17, ou compile diretamente via terminal:

```bash
./gradlew assembleDebug
```
