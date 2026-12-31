# Changelog

## [2.0.0](https://github.com/OutlastTrialsStats/discord-bot/compare/v1.5.0...v2.0.0) (2026-12-31)


### ⚠ BREAKING CHANGES

* **api:** use the public API with an API key ([#100](https://github.com/OutlastTrialsStats/discord-bot/issues/100))

### Features

* **api:** use the public API with an API key ([#100](https://github.com/OutlastTrialsStats/discord-bot/issues/100)) ([05040ff](https://github.com/OutlastTrialsStats/discord-bot/commit/05040ff16cdf1b94fb673653855e4f93928b0b80))


### Dependencies

* **deps:** bump gradle-wrapper from 9.9.1 to 9.9.3 ([#94](https://github.com/OutlastTrialsStats/discord-bot/issues/94)) ([2f97247](https://github.com/OutlastTrialsStats/discord-bot/commit/2f9724793be980ad165e37c49efeb262aa69cbbf))
* **deps:** bump gradle-wrapper from 9.9.3 to 9.9.4 ([#97](https://github.com/OutlastTrialsStats/discord-bot/issues/97)) ([ef6bb3d](https://github.com/OutlastTrialsStats/discord-bot/commit/ef6bb3db64ddad833ec3e69ee66e7040f0cd4b88))
* **deps:** bump net.dv8tion:JDA from 6.7.0 to 6.8.0 ([#98](https://github.com/OutlastTrialsStats/discord-bot/issues/98)) ([cb678c2](https://github.com/OutlastTrialsStats/discord-bot/commit/cb678c2ba60014d93e388eef0f0451dedbb19cec))
* **deps:** bump org.openapi.generator from 7.27.0 to 7.28.0 ([#93](https://github.com/OutlastTrialsStats/discord-bot/issues/93)) ([1b0af96](https://github.com/OutlastTrialsStats/discord-bot/commit/1b0af96330a8489ce02d907a16bd1bb8e9ef4fe1))
* **deps:** bump org.springframework.boot from 4.1.2 to 4.2.0 ([#91](https://github.com/OutlastTrialsStats/discord-bot/issues/91)) ([c56c7de](https://github.com/OutlastTrialsStats/discord-bot/commit/c56c7def5b2b45e1b55dd755a3a88dd13026859f))
* **deps:** bump org.springframework.boot from 4.2.0 to 4.2.1 ([#99](https://github.com/OutlastTrialsStats/discord-bot/issues/99)) ([8654d4a](https://github.com/OutlastTrialsStats/discord-bot/commit/8654d4ae03511ced1752f90dbbed4f3b5cc426cd))

## [1.5.0](https://github.com/OutlastTrialsStats/discord-bot/compare/v1.4.1...v1.5.0) (2026-11-20)


### Features

* **command:** replace /setup subcommands with an interactive setup panel ([9c4887e](https://github.com/OutlastTrialsStats/discord-bot/commit/9c4887ed76fce03b4a46c9dc157accf8babb0a66))
* **command:** shorten setup panel texts and show the wizard first ([ae562b5](https://github.com/OutlastTrialsStats/discord-bot/commit/ae562b5e6e915a9c8e34f57cd408ed5b075049ad))
* **community-event:** allow several progress messages per server ([8c1da77](https://github.com/OutlastTrialsStats/discord-bot/commit/8c1da77deb3ddba22c0fd9e5decc381b492bac80))
* **community-event:** rename setup subcommand group to event ([d9c47f3](https://github.com/OutlastTrialsStats/discord-bot/commit/d9c47f36988be23f3b1a64329e61e7c9f69f89fa))
* **community-event:** show last update next to the rate ([c897f5c](https://github.com/OutlastTrialsStats/discord-bot/commit/c897f5c81ce5c0183fd84fe1b363dd3d596ecbeb))
* **community-event:** simplify the progress message layout ([c06f953](https://github.com/OutlastTrialsStats/discord-bot/commit/c06f953d1b3b0574dad0188e0b7f8c9b2891580e))
* **guild:** store public invite links and track bot presence ([7384387](https://github.com/OutlastTrialsStats/discord-bot/commit/73843877fa1d8b2833ee59b63fa0a51c7386f682))
* **leaderboard:** add escalation and intel categories with autocomplete ([9bf34da](https://github.com/OutlastTrialsStats/discord-bot/commit/9bf34da19f2d357e32cb6f31553659f0b1a5fa1f))
* **setup:** ask for auto-nickname and community event in /setup start ([e85716e](https://github.com/OutlastTrialsStats/discord-bot/commit/e85716eeda74e3229dd710a8d458ee9dbd96713d))


### Code Refactoring

* **community-event:** simplify multi-message handling ([2f422fe](https://github.com/OutlastTrialsStats/discord-bot/commit/2f422fe44f36dd8512e22ffbab1afd87c84d7fbe))
* remove all code comments ([505d2a4](https://github.com/OutlastTrialsStats/discord-bot/commit/505d2a44559868ac5217831802fc0a61674e2865))


### Documentation

* split readme into docs pages ([ab3cf4a](https://github.com/OutlastTrialsStats/discord-bot/commit/ab3cf4acd3f5ad1da29bd3df7b7ad05b784e65fd))
* use the Outlast Trials Stats name ([5c226f7](https://github.com/OutlastTrialsStats/discord-bot/commit/5c226f7a97cd0cf4c56a939b5359a72a650c80ea))

## [1.4.1](https://github.com/OutlastTrialsStats/discord-bot/compare/v1.4.0...v1.4.1) (2026-11-20)


### Bug Fixes

* **community-event:** break bean cycle on startup ([3c3af16](https://github.com/OutlastTrialsStats/discord-bot/commit/3c3af160e943a23272183f0fbfc3642c9f0bdd73))


### Continuous Integration

* link discord post title ([3a73530](https://github.com/OutlastTrialsStats/discord-bot/commit/3a73530f43bbe7897fdaad56410acd1cbc9f6e73))

## [1.4.0](https://github.com/OutlastTrialsStats/discord-bot/compare/v1.3.5...v1.4.0) (2026-11-20)


### Features

* **community-event:** show live community event progress (phases, progress bar, ETA) and ping roles when a phase is reached or about to be reached (`/setup community-event`)


### Bug Fixes

* **setup:** `/setup` now requires the Manage Roles permission, and linking unsafe roles (@everyone, admin/moderator roles, roles above the bot) is blocked
* **setup:** `/setup delete` only deletes roles the bot created itself and just unlinks all others
* **setup:** role setup reports roles it could not create and no longer stops halfway
* **roles:** roles are no longer removed when the TOTStats backend is temporarily unavailable
* **roles:** account verification now reliably assigns roles, and auto-nicknames skip members the bot cannot rename
* **roles:** `/sync-all` is faster and has a 10 minute cooldown
* **commands:** fixed "The application did not respond" on slow responses
* **leaderboard:** large leaderboards stay within Discord limits, show missing mentions again, and old messages are cleaned up reliably
* **messages:** custom message imports are validated, and placeholders are always filled in


### Code Refactoring

* **api:** simplify verification poll, API client error handling and message locale caching ([27e79a2](https://github.com/OutlastTrialsStats/discord-bot/commit/27e79a288c1b8e33b03bb7bf77d3fe01c6b943e6))
* **leaderboard:** share message deletion helper and drop unused binding code ([b4e3c35](https://github.com/OutlastTrialsStats/discord-bot/commit/b4e3c35614d0ed9a3c7ed97047a8ad489217bdcf))


### Dependencies

* **deps:** bump gradle-wrapper from 9.8.1 to 9.8.2 ([9b9d4f8](https://github.com/OutlastTrialsStats/discord-bot/commit/9b9d4f821ddb828ad9e32d3095211a38d21acf91))
* **deps:** bump gradle-wrapper from 9.8.2 to 9.9.1 ([2503430](https://github.com/OutlastTrialsStats/discord-bot/commit/2503430209a15f2f3b0b14aca8be28f8b3ee0ed3))
* **deps:** bump org.openapi.generator from 7.26.0 to 7.27.0 ([e11c378](https://github.com/OutlastTrialsStats/discord-bot/commit/e11c37816d60630925674237ca1ae4815a57efe3))
* **deps:** bump org.springdoc:springdoc-openapi-starter-webflux-ui ([c06039e](https://github.com/OutlastTrialsStats/discord-bot/commit/c06039ec3b639e9bb3ede2d48087892850cfc3bf))
* **deps:** bump org.springframework.boot from 4.1.1 to 4.1.2 ([20fc12b](https://github.com/OutlastTrialsStats/discord-bot/commit/20fc12b5e546f84d1b6bd1d0f6907a0b8a815c90))


### Documentation

* describe editing the discord changelog ([ee94571](https://github.com/OutlastTrialsStats/discord-bot/commit/ee94571a9284a7e2119902637895de0baa7d4c66))
* note how to keep changes out of the discord post ([b4bf0a4](https://github.com/OutlastTrialsStats/discord-bot/commit/b4bf0a481d8b40a402f9b13d2dbd5513439dc25f))


### Continuous Integration

* add announce workflow ([421f55e](https://github.com/OutlastTrialsStats/discord-bot/commit/421f55e41f48fa26c0578d65b8aac61322e77baa))
* announce releases on discord ([0c526bf](https://github.com/OutlastTrialsStats/discord-bot/commit/0c526bf2be945244e3561aa3d7af2494de72ca98))

## [1.3.5](https://github.com/OutlastTrialsStats/discord-bot/compare/v1.3.4...v1.3.5) (2026-10-18)


### Bug Fixes

* **role:** stop member loading from timing out during role sync ([c90ea5b](https://github.com/OutlastTrialsStats/discord-bot/commit/c90ea5bf4970dc6a634114a02051dc97b43b0ca9))


### Continuous Integration

* bump gradle/actions from 5 to 6 ([8d51315](https://github.com/OutlastTrialsStats/discord-bot/commit/8d51315f148b9c3aa9a2055d90e1ca6cdedb61a0))
* bump gradle/actions from 5 to 6 ([e46d4d2](https://github.com/OutlastTrialsStats/discord-bot/commit/e46d4d2562b88ab428c36d31bbb054857aa99795))
* set up buildx for docker layer caching in verify ([4f12b8a](https://github.com/OutlastTrialsStats/discord-bot/commit/4f12b8a90100dc4f3958b52c16fa439a6de769cf))

## [1.3.4](https://github.com/OutlastTrialsStats/discord-bot/compare/v1.3.3...v1.3.4) (2026-10-08)


### Performance Improvements

* cap the bot's memory use ([77d9b02](https://github.com/OutlastTrialsStats/discord-bot/commit/77d9b0287aec4254bb3904b5317961a53e1b7543))
* cap the bot's memory use ([a2af46f](https://github.com/OutlastTrialsStats/discord-bot/commit/a2af46f33115e642de2d1da4f86c432ba1296ee9))

## [1.3.3](https://github.com/OutlastTrialsStats/discord-bot/compare/v1.3.2...v1.3.3) (2026-10-05)


### Bug Fixes

* **leaderboard:** support news channels and skip inaccessible channels ([0ffa3b1](https://github.com/OutlastTrialsStats/discord-bot/commit/0ffa3b16bdab38872f0cd6ab142b14121470cb89))
* **leaderboard:** support news channels and skip inaccessible channels ([ce267d1](https://github.com/OutlastTrialsStats/discord-bot/commit/ce267d16b247b1b9a5848d8e4c36838ef3a42c7c))


### Miscellaneous Chores

* **deps-dev:** bump org.openapitools:openapi-generator-maven-plugin ([9fa788e](https://github.com/OutlastTrialsStats/discord-bot/commit/9fa788e8147e0de8574c840cd6b5935ad0eb808a))
* **deps-dev:** bump org.openapitools:openapi-generator-maven-plugin from 7.24.0 to 7.25.0 ([627f8ba](https://github.com/OutlastTrialsStats/discord-bot/commit/627f8ba7fbc2572a91f61c230feb3f6e59876b89))


### Dependencies

* **deps:** bump org.apache.maven:apache-maven from 3.9.12 to 3.9.16 ([1946d84](https://github.com/OutlastTrialsStats/discord-bot/commit/1946d84fc26365e344866a5d6631489fb27e1e15))
* **deps:** bump org.apache.maven:apache-maven from 3.9.16 to 3.10.0 ([8be9f94](https://github.com/OutlastTrialsStats/discord-bot/commit/8be9f946016fbf4603457ed102fb5eb166160c7f))
* **deps:** bump org.openapitools:jackson-databind-nullable ([03d33d3](https://github.com/OutlastTrialsStats/discord-bot/commit/03d33d37264f875a3a014b67d1e33d0dbae84a3f))
* **deps:** bump org.openapitools:openapi-generator-cli ([6da3da6](https://github.com/OutlastTrialsStats/discord-bot/commit/6da3da6e41bbf3d3afe143cf0a5f2749effc6a06))
* **deps:** bump org.springdoc:springdoc-openapi-starter-webflux-ui ([3e180d7](https://github.com/OutlastTrialsStats/discord-bot/commit/3e180d7138cd1fc72b1fc2c27a7a8be7f5e0c72b))
* **deps:** bump org.springframework.boot:spring-boot-starter-parent ([5bce9d5](https://github.com/OutlastTrialsStats/discord-bot/commit/5bce9d5473977d50f39227e727b46c580190962f))


### Continuous Integration

* bump actions/setup-java from 5 to 6 ([b33d20f](https://github.com/OutlastTrialsStats/discord-bot/commit/b33d20fbf338f333bf2d1f4a66eebb7f6f12737f))
* bump actions/setup-java from 5 to 6 ([744ff71](https://github.com/OutlastTrialsStats/discord-bot/commit/744ff71ee72cd3bcccd96d317c301db5f65ab5ab))

## [1.3.2](https://github.com/OutlastTrialsStats/discord-bot/compare/v1.3.1...v1.3.2) (2026-08-08)


### Miscellaneous Chores

* **ci:** add manual workflow to publish branch images to GHCR ([4ef3bdc](https://github.com/OutlastTrialsStats/discord-bot/commit/4ef3bdc5134db31a424c8117b63d9ac2b2f66a48))
* **ci:** add manual workflow to publish branch images to GHCR ([d3adf86](https://github.com/OutlastTrialsStats/discord-bot/commit/d3adf86fdd927b390c3abf01159a387b702a8542))
* **deps:** bump org.springdoc:springdoc-openapi-starter-webflux-ui ([368b12f](https://github.com/OutlastTrialsStats/discord-bot/commit/368b12f10429725e37811f8be109e76336c88190))
* **deps:** bump org.springdoc:springdoc-openapi-starter-webflux-ui from 3.0.3 to 3.1.0 ([58f18b0](https://github.com/OutlastTrialsStats/discord-bot/commit/58f18b09123098f74d9c0ee74070bedd9b45689a))


### Continuous Integration

* bump actions/checkout from 4 to 7 ([08915d1](https://github.com/OutlastTrialsStats/discord-bot/commit/08915d11637370a695bab4c841080c7d42e2d51c))
* bump actions/checkout from 4 to 7 ([a810355](https://github.com/OutlastTrialsStats/discord-bot/commit/a81035503a43e3172fab19f00799bd1294bec051))
* bump actions/setup-java from 4 to 5 ([8285a18](https://github.com/OutlastTrialsStats/discord-bot/commit/8285a18f03d0c72b75ef03d239c4d3d1383339e0))
* bump actions/setup-java from 4 to 5 ([9bdbe50](https://github.com/OutlastTrialsStats/discord-bot/commit/9bdbe50dbc12e473b9d323f984829d695ee13136))
* bump docker/build-push-action from 6 to 7 ([88d419f](https://github.com/OutlastTrialsStats/discord-bot/commit/88d419f988f8eed4e4c4f4b44762f9afc8361458))
* bump docker/build-push-action from 6 to 7 ([bc6642f](https://github.com/OutlastTrialsStats/discord-bot/commit/bc6642f6ffd25ce8aead600be50d485a80379570))
* bump docker/login-action from 3 to 4 ([1a2b624](https://github.com/OutlastTrialsStats/discord-bot/commit/1a2b62426ff54ccec0536a2162b1375f304ca538))
* bump docker/login-action from 3 to 4 ([237b27e](https://github.com/OutlastTrialsStats/discord-bot/commit/237b27e8b8fa3e0052e370c7e5147cae702d283d))
* bump docker/metadata-action from 5 to 6 ([638b705](https://github.com/OutlastTrialsStats/discord-bot/commit/638b705b645f234c7f79956e913c8a35ecf8b2b4))
* bump docker/metadata-action from 5 to 6 ([44f0c59](https://github.com/OutlastTrialsStats/discord-bot/commit/44f0c59e36201504b040d34a05e7704316648ad4))
* bump docker/setup-buildx-action from 3 to 4 ([41256b5](https://github.com/OutlastTrialsStats/discord-bot/commit/41256b57bdb62f15c16526768547e59bfc52d487))
* bump docker/setup-buildx-action from 3 to 4 ([bc571e2](https://github.com/OutlastTrialsStats/discord-bot/commit/bc571e2e9a90612df63f37cc2cdfc5ec224869a3))
* clean up comments in Dependabot config ([790dbd9](https://github.com/OutlastTrialsStats/discord-bot/commit/790dbd9b11bec3df893cdc2071c1201d8516c8ef))
* switch releases to release-please ([18a4752](https://github.com/OutlastTrialsStats/discord-bot/commit/18a475284ecf6e3a3be50ee15b1b6ead54f5c0e0))
* switch releases to release-please ([fcced82](https://github.com/OutlastTrialsStats/discord-bot/commit/fcced821a35b489e74563f62dd49880053c59f9a))

## [1.3.1] - 2026-08-02

- fix(leaderboard): avoid Discord 429 rate limits on scheduled message edits (8ce2402)
- chore(deps-dev): bump org.openapitools:openapi-generator-maven-plugin (9556a35)
- chore(deps): bump org.openapitools:jackson-databind-nullable (7ace560)
- chore(deps): bump org.openapitools:openapi-generator-cli (81ec90d)
- chore(deps): bump net.dv8tion:JDA from 6.4.2 to 6.5.0 (de8fe8a)
- chore(deps): bump org.springframework.boot:spring-boot-starter-parent (b90a692)
- chore(deps-dev): bump org.openapitools:openapi-generator-maven-plugin (806cbd0)
- chore(deps): bump net.dv8tion:JDA from 6.4.1 to 6.4.2 (bcf9da5)
- chore(deps): bump org.openapitools:openapi-generator-cli (861cd42)

## [1.3.0] - 2026-04-26

- chore(deps): bump org.springframework.boot:spring-boot-starter-parent (9b3905c)
- Rename `PublicLeaderboardsCommand` to `ToggleUserCommandVisibility` and update schema (bf33792)
- Update link from `/verify` to `/link` throughout codebase (017df05)
- chore(deps): bump org.springdoc:springdoc-openapi-starter-webflux-ui (c708d5d)
- Rename `LeaderboardVisibilityCommand` to `PublicLeaderboardsCommand` and enhance guild server schema (4c89d5e)
- Add `LeaderboardVisibilityCommand` and connected account role management (efbe1da)

## [1.2.6] - 2026-04-11

- Add `RoleDeleteListener` to handle stale role mappings cleanup (f36bacb)

## [1.2.5] - 2026-04-11

- Improve logging and error handling in `RoleAssignmentService` (84b32b9)

## [1.2.4] - 2026-04-11

- Add error handling to syncMember in VerificationPollScheduler (d9a9d09)
- Refine sync result tracking and messaging (9b379d3)
- Validate channel type for leaderboard setup command (19334c2)
- Improve role assignment logging and error handling (1f3017e)

## [1.2.3] - 2026-04-11

- Add new fields to Discord schema and profile mapping (3e8c503)
- Refactor `updateNicknameIfEnabled` to avoid redundant `displayName` extraction (3b45c80)
- Add logging for role assignment success and failure (b1ae43f)
- Adding Permission Error Handling (294345f)
- Fix Command Handling (653261e)

## [1.2.2] - 2026-04-10

- Prevent duplicate processing of verifications in `VerificationPollScheduler` with ID-based tracking (5f00909)

## [1.2.1] - 2026-04-10

- Add JavaTimeModule to WebClient's ObjectMapper configuration (bf9d1b1)
- Update verification link in message properties to include `/verify` endpoint (e961079)
- Update README to include leaderboard and nickname sync features (9ad471f)

## [1.2.0] - 2026-04-10

- Update README and tests to include auto-nickname feature (bd6fc5b)
- Refactor RoleAssignmentService to use method reference for auto-nickname check (1d0d8d4)
- Add NicknameCommand with auto-nickname support and integration (381f44b)
- Add verification poll and bulk profile syncing functionality (fad485d)
- Update README: enhance invite badge style and add direct invite link (cc17083)
- Add invite link badge to README.md (7d924fb)
- chore(deps): bump net.dv8tion:JDA from 6.3.2 to 6.4.1 (084d96f)

## [1.1.0] - 2026-04-02

- Add Liquibase integration with initial database schema and configuration (b159bca)
- Refactor tests for leaderboard updates and threshold validations, adding Season Invasion Points and improving mock configuration (9550d72)
- Add support for Season Invasion Points roles and leaderboard updates (29d347b)

## [1.0.3] - 2026-03-27

- Bump org.openapitools:jackson-databind-nullable from 0.2.9 to 0.2.10 (#23) (a5734b0)
- Bump org.openapitools:openapi-generator-maven-plugin (#24) (0f0719b)
- Bump org.springframework.boot:spring-boot-starter-parent (#25) (95f901f)
- Bump org.openapitools:openapi-generator-cli from 7.20.0 to 7.21.0 (#26) (46f2518)

## [1.0.2] - 2026-03-21

- Bugfixes (#22) (8a1ad8e)

## [1.0.1] - 2026-03-21

- Remove incomplete leaderboard categories (#21) (771f2cb)
- Simplify member count retrieval in MemberCountScheduler (#20) (f39590e)

## [1.0.0] - 2026-03-21

- Bump org.springdoc:springdoc-openapi-starter-webflux-ui (#6) (11f541d)
- Bump org.springframework.boot:spring-boot-starter-parent (#17) (82a8f18)
- Bump org.testcontainers:junit-jupiter from 1.21.1 to 1.21.4 (#18) (40f028e)
- Bump org.testcontainers:postgresql from 1.21.1 to 1.21.4 (#19) (d4c03d1)
- Migrate from JDAC to native JDA interactions and refactor command handling system (#16) (dae5e36)
- Add Leaderboard (#15) (4711320)

## [0.1.0] - 2026-03-18

Initial release, including the out-of-order tags `v0.0.2`–`v0.0.4` and `v0.1.1`.

- Update (#14) (2b683f5)
- Adding TERMS_OF_SERVICES.md (#12) (511da45)
- Update Role Color and Fix InputStreamReader (#11) (7810fa7)
- Add Maven cache and improve user setup (#13) (95afbe6)
- Enable manual trigger for verification workflow (f3e0dee)
- Add Maven cache and improve user setup (#10) (f38e080)
- Add LICENSE file with Non-Commercial MIT Clause (#9) (582f12e)
- Set memory limits for Docker services and configure Java max RAM allocation (#8) (ddddce1)
- Containerize build process in Dockerfile (344bb66)
- Update bump-version workflow (fcecbaa)
- Add GitHub Actions workflow for verifying pull requests (7c41782)
- Addind Tests (#7) (e1e2c8d)
- Bump org.openapitools:openapi-generator-cli from 7.17.0 to 7.20.0 (#4) (a56ff92)
- Bump org.openapitools:openapi-generator-maven-plugin (#5) (cb6efe1)
- Bump org.openapitools:jackson-databind-nullable from 0.2.6 to 0.2.9 (#3) (10f4211)
- Setup (#1) (0cee594)
- first commit (eba72d9)
