# SAATHI Cloudflare AI Worker

આ Worker SAATHI Android એપના હાલના API કરાર સાથે મેળ ખાય છે:

- `GET /health` → `{"ok":true,"ai_configured":true}`
- `POST /chat` → JSON body માં `message`, `language`, `messages`; જવાબમાં `{"reply":"..."}`

## મોડેલ અને મફત મર્યાદા

ડિફોલ્ટ મોડેલ `@cf/zai-org/glm-4.7-flash` છે. Cloudflare Workers AI ની હાલની દસ્તાવેજીકૃત મફત મર્યાદા કુલ 10,000 Neurons પ્રતિ દિવસ છે. મર્યાદા પૂરી થાય તો વિનંતીઓ નિષ્ફળ થઈ શકે છે. કોઈ પેઇડ પ્લાનમાં અપગ્રેડ ન કરવો.

## સુરક્ષા નોંધ

- API token Android APK માં નથી; Worker binding વાપરે છે.
- Worker સંદેશા/ચેટ ઇતિહાસને log કે database માં સાચવતો નથી.
- કોડમાં પ્રતિ-IP best-effort નાનું throttle છે; તે મજબૂત production rate limiting નથી.
- Public endpoint હોવાથી વાસ્તવિક ઉપયોગ પહેલાં Cloudflare dashboard પર યોગ્ય rate limit / abuse controls સેટ કરાવવાના રહેશે.
- કોઈ વપરાશકર્તા સંવેદનશીલ માહિતી મોકલે નહીં.

## Deploy કરવાની પૂર્વશરતો

Cloudflare એકાઉન્ટ અને Workers AI સક્રિયકરણ જરૂરી છે. Cloudflareની ઉંમર/સેવા શરતોનું પાલન કરવું; જરૂરી હોય તો માતા-પિતા/વાલી એકાઉન્ટ સંભાળે. આ repository માંથી Worker આપમેળે deploy થતો નથી. કોઈ credential અથવા API token GitHub માં commit ન કરવો.

Deploy પહેલાં Cloudflare dashboard/CLI માં મફત Workers plan અને AI binding ચકાસો. Workers AI સ્થાનિક ટેસ્ટમાં પણ વાસ્તવિક inference ચલાવી શકે છે, તેથી અજાણતાં quota વપરાઈ શકે છે. Deployment માટે અધિકૃત વાલી/એકાઉન્ટ સંચાલકની મંજૂરી જરૂરી છે.

## Deploy

આ ફોલ્ડરમાંથી Wrangler વાપરી શકાય:

```sh
npx wrangler deploy
```

Deploy થયા પછી મળતું `https://<worker-name>.<account>.workers.dev` સરનામું એપમાં સેટ કરવું; એપનું chat URL `/chat` અને health URL `/health` છે.
