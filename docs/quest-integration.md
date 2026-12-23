# Quest / progression integration (optional)

Khaos Nexus has no hard dependency on any quest mod. Hunter's Path advancements always load. When FTB Quests is installed, the mod copies a small Hunter's Path chapter into `config/ftbquests/quests/chapters/` if that file is missing. The chapter covers taking the Hunter Card, clearing the first E gate, spending a skill point, and visiting a Guild Desk. Rewards use the registered `khaosnexus:hunter_xp` type.

## Advancement trigger (always on)
`khaosnexus:hunter_event` with conditions `event`, optional `value`, optional `min`.

| event | value | min compares |
|---|---|---|
| gate_cleared | gate rank (e,d,c,b,a,s) | - |
| rank_up | new hunter rank | rank tier (E=0 … S=5) |
| class_selected | class id | - |
| bounty_completed | gates, raids, spire | - |
| raid_boss_killed | boss entity id | - |
| spire_floor | floor number | floor cleared |
| title_earned | title id | - |
| skill_spent | - | - |
| guild_desk | - | - |

Example `data/mypack/advancement/clear_s_gate.json`:
```json
{"criteria":{"c":{"trigger":"khaosnexus:hunter_event","conditions":{"event":"gate_cleared","value":"s"}}}}
```
Use it from FTB Quests with an Advancement task.

## FTB Quests stages (only when FTB Quests is installed and `compat.ftbQuests` is on)
Stages go through FTB Library's stage provider (player tags by default, or KubeJS / Game Stages when a pack installs one), so FTB Quests `ftbquests:gamestage` tasks see them. Tested with FTB Quests 2101.1.36:
`khaosnexus.gate_cleared`, `khaosnexus.gate_cleared.<rank>`, `khaosnexus.rank.<rank>`,
`khaosnexus.class_chosen`, `khaosnexus.class.<id>` (only the current class),
`khaosnexus.bounty`, `khaosnexus.bounty.<id>`, `khaosnexus.raid_boss`, `khaosnexus.raid_boss.<ns>.<path>`,
`khaosnexus.spire.<floor>` (every 5th floor), `khaosnexus.title.<id>`.
For advancement tasks use `type: "ftbquests:advancement"` pointing at a datapack advancement with the `khaosnexus:hunter_event` trigger. Note the task type ids need the `ftbquests:` namespace; a bare `stage` is rewritten to `custom` by FTB Quests.
