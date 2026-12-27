# AFTERFALL — Backend Multiplayer Dedicado (Fase 4 Blueprint)

Este diretório documenta a arquitetura de servidor autoritativo para os modos:
- **Lei da Sobrevivência (PvP)** — até 20 jogadores/servidor, invasões, roubo e ranking sazonal.
- **Nova Esperança (Co-op)** — até 20 jogadores/servidor, comunidades, reputação e agricultura coletiva.

## Stack Recomendada
- **Runtime autoritativo**: ASP.NET Core (C#) ou servidor JVM/Kotlin Ktor com loop fixo de **20 Hz** (`FIXED_TICK_DT = 0.05s`).
- **Persistência**: PostgreSQL usando `server/schema.sql` (snapshots incrementais a cada 30s).
- **Cache/Presença**: Redis para matchmaking, sessão e broadcast entre shards.
- **Containerização**: Docker Compose / Linux dedicado.

## Contratos Já Implementados no Cliente Android
- `game/multiplayer/MultiplayerProtocol.kt`
  - `MultiplayerConfig`: limite de 20 jogadores, tick rate 20 Hz, velocidades máximas e raio de interação.
  - `AntiCheatValidator`: validação de sequência contra replay, velocidade máxima a pé/veículo e alcance de interação.
  - `InterestManager`: filtragem por visibilidade de chunks (`chunkRadius = 2`), reduzindo banda em até 80%.
  - `PacketCodec`: serialização JSON para entrada, posição e validação.

## Próximos Passos de Infraestrutura (requer hospedagem externa)
1. Provisionar PostgreSQL e aplicar `server/schema.sql`.
2. Subir o serviço autoritativo expondo WebSocket/UDP seguro (`wss://`).
3. Inserir a URL do servidor no campo de servidor em **Configurações** no cliente Android para habilitar os modos **Lei da Sobrevivência** e **Nova Esperança**.
