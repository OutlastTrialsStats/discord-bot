# Self-Hosting with Docker

The easiest way to run the bot is with Docker.

## 1. Create an API key

The bot reads all player data from the [Outlast Trials Stats API](https://outlasttrialsstats.com/api-docs), so it needs a key:

1. Sign in on [outlasttrialsstats.com](https://outlasttrialsstats.com).
2. Open **Settings → API** and create a key. It is shown only once.
3. Set it as `TOTSTATS_API_KEY` in the next step.

Keep the key private, it belongs to your account. Without a key the bot does not start. If the key is wrong or its limit is used up, the bot leaves all roles as they are and writes the reason to the log.

## 2. Set up `docker-compose.yml`

```yaml
services:
  bot:
    container_name: totstats-discord-bot
    image: ghcr.io/outlasttrialsstats/discord-bot:latest
    restart: always
    mem_limit: 1g
    environment:
      DISCORD_BOT_TOKEN: "your-bot-token"
      TOTSTATS_API_KEY: "your-api-key"
      SPRING_DATASOURCE_URL: "jdbc:postgresql://postgres:5432/totstats"
      SPRING_DATASOURCE_USERNAME: "totstats"
      SPRING_DATASOURCE_PASSWORD: "change-me"
    depends_on:
      - postgres

  postgres:
    container_name: totstats-discord-postgres
    image: postgres:17
    restart: always
    mem_limit: 512m
    environment:
      POSTGRES_USER: totstats
      POSTGRES_PASSWORD: change-me
      POSTGRES_DB: totstats
    volumes:
      - postgres_data:/var/lib/postgresql/data

volumes:
  postgres_data:
```

## 3. Start the bot

```bash
docker compose up -d
```

## 4. Invite the bot

Invite the bot to your server using the OAuth2 URL from the Developer Portal with the `bot` and `applications.commands` scopes.

## Limit and intervals

A free key has 500 requests per week. These settings decide how many the bot uses:

| Variable | Default | What it does | Requests |
|---|---|---|---|
| `ROLE_SYNC_INTERVAL` | `12h` | Updates the roles of all members | 1 per 50 members, for each server |
| `LEADERBOARD_INTERVAL` | `6h` | Updates the posted leaderboards | 1 per page |
| `NEW_LINK_INTERVAL` | `false` (off) | Looks for members who linked their account since the last role sync | 1 per 50 members without a linked account |

The bot also syncs all roles once after every start. New members are looked up together every 30 seconds, `/sync-profile` needs one request, and a leaderboard page is reused for 10 minutes. Community events are free.

Example: a server with 1,000 members and one leaderboard page needs about 310 requests per week with the defaults. For a bigger server choose longer intervals, or ask for a higher limit on our Discord.
