# Attribution

This skill is an Android/Compose adaptation of **unslop** by Damir Sokolovsky.

- Upstream: https://github.com/heydamir/unslop
- Pinned commit: `620163eedb3529d9cd23a3994ed8d287d06f760d`
- Upstream skill: `skills/unslop/SKILL.md`
- Licence: Creative Commons Attribution 4.0 International (CC-BY-4.0)
- Upstream author: Damir Sokolovsky ([@heydamir](https://x.com/heydamir),
  https://heydamir.design/unslop)

Changes for this repository:

- Rewritten for Jetpack Compose, `dp`/`sp`, Android accessibility and IndieHost's
  graphite/amber token system.
- Replaced web/CSS examples with the launcher's shell, dock, list and settings patterns.
- Removed the story-video and image-generation workflows, which need tooling and assets
  this offline launcher does not use.
- Added IndieHost's hard constraints: no network, no new icon/font/asset dependency, no
  generated game art.

The full CC-BY-4.0 text is in [LICENSE](LICENSE). This attribution file and the licence
must stay with the skill if it is copied or adapted again.
