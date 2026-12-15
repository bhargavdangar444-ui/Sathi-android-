સાથી – મારો ગુજરાતી AI મિત્ર
Android source આવૃત્તિ 0.5.0

આ રિપોઝિટરીમાં Android એપ્લિકેશનનો સોર્સ કોડ છે. આ ZIP અથવા રિપોઝિટરી પોતે APK નથી.

હાલની સુવિધાઓ:
- ગુજરાતી native chat interface.
- TalkBack માટે accessibility descriptions અને live announcements.
- Android Speech Recognizer દ્વારા gu-IN ભાષામાં અવાજ ઓળખવાનો પ્રયાસ.
- Android Text-to-Speech દ્વારા gu-IN અવાજમાં જવાબ બોલવાનો પ્રયાસ; ફોનમાં ગુજરાતી voice data હોવું જરૂરી છે.
- મર્યાદિત offline rule-based replies.
- HTTPS backend સાથે ઓનલાઇન AI જોડાણ માટે એપમાં server URL સેટ કરવાની સુવિધા.
- API key એપમાં નહીં, backend server environment માં રાખવાની રચના.

ઓનલાઇન AI હજુ આપમેળે ચાલુ નથી. Backend ને સુરક્ષિત HTTPS hosting પર deploy કરવો, AI_API_KEY અને જરૂરી environment variables ગોઠવવા અને એપમાં /chat endpoint નું HTTPS URL સેટ કરવું પડશે. Backend sample production-ready નથી; જાહેર ઉપયોગ પહેલાં authentication, rate limiting, abuse protection, monitoring અને HTTPS reverse proxy જરૂરી છે.

APK build:
GitHub Actions માં “Build SAATHI Android APK” workflow push પછી આપમેળે ચાલે છે અથવા Actions tab માંથી manually ચલાવી શકાય છે. સફળ build પછી SAATHI-debug-APK artifact મળે છે.

મર્યાદાઓ:
- આ Debug APK છે, Play Store release build નથી.
- આ કાર્યપર્યાવરણમાં Android SDK ઉપલબ્ધ નથી; તેથી Samsung Galaxy A06 પર compile/device testing અહીંથી થયાનું કહી શકાય નહીં.
- 3D avatar, lip-sync અને વ્યક્તિગત ચહેરો/અવાજ હજી ઉમેરવાના બાકી છે.
- ગુજરાતી Speech Recognition અને TTS ફોનની ભાષા સેવાઓ પર આધારિત છે.
