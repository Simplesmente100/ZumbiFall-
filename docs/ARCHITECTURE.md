# AFTERFALL — Sobreviva ao Fim (Arquitetura Técnica)

## 1. Diagnóstico Real do Ambiente
- **Unity 6 LTS / C# / URP:** não instalado neste container de build na nuvem.
- **ASP.NET Core / PostgreSQL / Redis / Docker:** não disponíveis para deploy de servidor dedicado neste ambiente.
- **Ferramentas disponíveis:** Android SDK, Gradle 9.3.1, JDK, Kotlin, Jetpack Compose, OpenGL ES 2.0/3.0, Room (SQLite), Coil, Robolectric e Git.

## 2. Decisão Arquitetural
Para entregar imediatamente um **APK Android realmente jogável** (sem entregar apenas texto/planejamento), o protótipo jogável foi construído como um aplicativo Android nativo modular em **Kotlin + Jetpack Compose + Motor 3D OpenGL ES**, estruturado nos mesmos domínios funcionais do Prompt Mestre para futura evolução ou porte direto para Unity 6 LTS.

## 3. Módulos Implementados
| Módulo | Arquivo(s) | Responsabilidade |
|---|---|---|
| Core & Catálogo | `game/core/GameModels.kt`, `ItemCatalog.kt` | Modelos de dados, biomas, clima, itens, receitas, edifícios, IA e eventos |
| Mundo Procedural | `game/world/WorldGenerator.kt` | Terreno determinístico por semente, rodovia, lago contaminado, ruínas, recursos e spawn de criaturas |
| Clima & Ciclo Dia/Noite | `game/world/WeatherSystem.kt` | Ciclo temporal dinâmico, transições climáticas e curvas de temperatura/radiação |
| Sobrevivência | `game/survival/SurvivalEngine.kt` | Fome, sede, sono, energia, temperatura corporal, radiação, abrigo, fogueira, crafting e consumo |
| IA de Criaturas | `game/ai/CreatureAiEngine.kt` | Máquina de estados finita (`PATROL`, `INVESTIGATE`, `CHASE`, `ATTACK`, `FLEE`, `DEAD`) com audição de ruídos e visão reduzida ao agachar |
| Motor 3D | `game/render/AfterfallShaders.kt`, `MeshBuilder.kt`, `AfterfallRenderer.kt`, `AfterfallSurfaceView.kt` | Renderização 3D em terceira pessoa, luz solar/lunar, fog atmosférico, luz pontual da fogueira, partículas de chuva/tempestade radioativa e preview de construção |
| Energia & Tecnologia | `game/electricity/PowerGridSystem.kt` | Geradores, painéis solares diurnos, baterias industriais e holofotes que repelem predadores |
| Veículos | `game/vehicles/VehicleSystem.kt` | Picape e moto dirigíveis com direção, combustível, danos, reabastecimento e reparo |
| Persistência Local | `game/persistence/AfterfallDatabase.kt` | Banco Room (SQLite), codec JSON compatível com saves anteriores, veículos, tech tree, reputação e simulação offline |
| Engine / ViewModel | `game/engine/AfterfallViewModel.kt` | Loop de simulação, física a pé e veicular, coleta, combate, construção, pesquisa, comércio, eventos e autosave |
| Interface Android | `game/ui/TitleScreen.kt`, `HudOverlay.kt`, `GamePanels.kt`, `AfterfallApp.kt` | HUD horizontal, minimapa, inventário, crafting/cozinha, construção/energia, árvore tecnológica, comércio NPC, mapa 480×480m com rádio e configurações |

## 4. O Que Está Pendente (Fases 4–5)
- Backend multiplayer autoritativo (20 jogadores, tick rate 20 Hz) para **Lei da Sobrevivência (PvP)** e **Nova Esperança (Co-op)** — requer infraestrutura externa (ASP.NET Core / PostgreSQL / Redis / Docker).
- Expansão do streaming de chunks de 480×480 m para 2×2 km e 8×8 km.
- Otimização final, balanceamento, áudio espacial e porte opcional para Unity 6 LTS / URP.
