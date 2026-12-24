# SAATHI Worker Deploy માર્ગદર્શિકા

આ માર્ગદર્શિકા SAATHI Android એપ માટે Cloudflare AI Worker deploy કરવા માટે છે.

## જરૂરી GitHub Repository Secrets

GitHub repository ખોલો: Settings → Secrets and variables → Actions → New repository secret.

બે secrets ઉમેરો:

- `CLOUDFLARE_API_TOKEN` — Cloudflare API token
- `CLOUDFLARE_ACCOUNT_ID` — Cloudflare account ID

Secret ની કિંમત repository code, README, issue અથવા chat message માં ન લખવી.

## Deploy ચલાવવાની રીત

1. Repository માં Actions ખોલો.
2. `Deploy SAATHI AI Worker` workflow પસંદ કરો.
3. `Run workflow` દબાવો.
4. Run પૂર્ણ થાય ત્યાં સુધી રાહ જુઓ.
5. સફળતા પછી deploy log માં દેખાતું `workers.dev` URL નોંધો.

## એપમાં સર્વર URL

એપમાં Worker નો base URL દાખલ કરો. ઉદાહરણરૂપ:

- Health: `https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev/health`
- Chat: `https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev/chat`

Health endpoint માં `ok: true` અને `ai_configured: true` મળવું જોઈએ.

## હાલની API રચના

- `GET /health` — Worker અને AI binding ની સ્થિતિ
- `POST /chat` — `message`, `language`, `messages` સ્વીકારે છે અને `reply` આપે છે.

## નોંધ

Deploy workflow પહેલાં JavaScript syntax અને unit tests ચલાવે છે. Cloudflare account પર Workers AI ઉપલબ્ધ અને સક્રિય હોવું જરૂરી છે. મફત મર્યાદા અને લાગુ પડતી શરતો Cloudflare dashboard માં તપાસવી.
