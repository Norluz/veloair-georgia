# Privacy Policy / კონფიდენციალურობის პოლიტიკა — ihaeri

**Effective Date / ძალაში შესვლის თარიღი:** January 2, 2027  
**Application / აპლიკაცია:** `ihaeri` (`ge.veloair.app`)  
**Repository / პროექტი:** https://github.com/Norluz/veloair-georgia

---

## English

### 1. Overview
`ihaeri` is an independent, non-governmental air quality, cycling/walking, and Tbilisi public transit information app. We respect your privacy: the app contains **no ads**, **no tracking SDKs**, and **does not sell or share personal data** with advertisers or data brokers.

### 2. Data Accessed & How It Is Used
- **Location (`ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`):** Used on-device to find the nearest air quality monitoring station, show weather forecasts, display nearby bus stops and shops, compute routes, and track optional stationary dwell time on your device. Coordinates are sent over HTTPS solely to the data providers listed below to answer your live request and are never stored on our servers.
- **Notifications (`POST_NOTIFICATIONS`):** Optional permission used to send alerts about significant air quality/weather changes, stationary reminders, and (on direct GitHub builds only) app updates.
- **Local Profile, Favorites & Pinned Spots:** Stored exclusively on your device using Android `SharedPreferences` (`allowBackup="false"`). Nothing in your profile is uploaded to any cloud server.
- **Optional Live Crowd Radar:** Only if you explicitly turn on cycling/walking broadcast status, the app publishes a random anonymous device ID, activity type, city name, and rounded coordinates (~500 m precision) to `ntfy.sh`.

### 3. Third-Party Data Providers
When you use live features, requests are made directly over HTTPS to:
- National Environmental Agency of Georgia (`air.gov.ge`) — public air quality stations
- Tbilisi Transport Company (`transit.ttc.com.ge`) — public transit stops, arrivals & vehicle positions
- Open-Meteo (`open-meteo.com`) — weather & air quality forecast
- OpenStreetMap / Overpass / Nominatim (`openstreetmap.org`) — map data, shops, traffic signals & geocoding
- OpenFreeMap (`openfreemap.org`) — vector map tiles
- Esri ArcGIS World Imagery & World Hillshade (`esri.com`) — satellite & terrain tiles
- Project OSRM (`router.project-osrm.org`) — walking & cycling route calculation
- ntfy.sh (`ntfy.sh`) — optional anonymous crowd radar relay

Each provider handles HTTP requests under its own privacy policy.

### 4. Data Retention & Deletion
- You can delete **all local user data** (profile, activity log, favorite stations, pinned dwell spots, and cached snapshots) at any time in the app: **რჩევები → წესები და წყაროები → ყველა ლოკალური მონაცემის წაშლა**.
- Uninstalling the app also permanently removes all local data.

### 5. Children's Privacy
`ihaeri` is suitable for general audiences and does not knowingly collect personal information from children under 13.

### 6. Contact
For privacy questions or data inquiries, please open an issue at:  
https://github.com/Norluz/veloair-georgia/issues

---

## ქართული

### 1. ზოგადი ინფორმაცია
`ihaeri` არის დამოუკიდებელი, არასამთავრობო აპლიკაცია ჰაერის ხარისხის, ველო/ფეხით მარშრუტებისა და თბილისის საზოგადოებრივი ტრანსპორტის შესახებ. აპლიკაციაში **არ არის რეკლამა**, **არ არის თრეკერები** და **არ ხდება პერსონალური მონაცემების გაყიდვა ან გადაცემა მესამე მხარეებისთვის სარეკლამო მიზნით**.

### 2. რა მონაცემებს იყენებს აპლიკაცია
- **ლოკაცია (GPS):** გამოიყენება უახლოესი სადგურის, ამინდის, გაჩერებების, მაღაზიების, მარშრუტებისა და 1 ადგილას დაყოვნების ტაიმერისთვის. კოორდინატები HTTPS-ით ეგზავნება მხოლოდ შესაბამის მონაცემთა წყაროებს და არ ინახება ჩვენს სერვერზე.
- **შეტყობინებები:** გამოიყენება ჰაერის/ამინდის ცვლილების, დაყოვნების შეხსენებისა და (GitHub პირდაპირი APK ვერსიის შემთხვევაში) განახლების შესახებ შეტყობინებისთვის.
- **ლოკალური პროფილი და მონიშნული ადგილები:** ინახება მხოლოდ თქვენს მოწყობილობაზე (`allowBackup="false"`).
- **არასავალდებულო ცოცხალი რადარი:** ჩართვისას იგზავნება მხოლოდ შემთხვევითი ანონიმური ID, აქტივობის ტიპი, ქალაქი და ~500 მ-ით დამრგვალებული კოორდინატი (`ntfy.sh`).

### 3. მონაცემების წაშლა
ყველა ლოკალური მონაცემის წაშლა ნებისმიერ დროს შეგიძლიათ აპლიკაციიდან: **რჩევები → წესები და წყაროები → ყველა ლოკალური მონაცემის წაშლა**, ან აპლიკაციის წაშლით.

### 4. კონტაქტი
კითხვებისა და შემოთავაზებებისთვის მოგვწერეთ: https://github.com/Norluz/veloair-georgia/issues
