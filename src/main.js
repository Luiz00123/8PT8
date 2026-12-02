import { Camera } from '@capacitor/camera';
import { Geolocation } from '@capacitor/geolocation';
import { LocalNotifications } from '@capacitor/local-notifications';
import './style.css';

const app = document.querySelector('#app');

app.innerHTML = `
  <main class="shell">
    <header>
      <div class="brand">8PT8<span>.</span></div>
      <div class="tag">ANDROID TEST ENVIRONMENT</div>
    </header>

    <section class="intro">
      <p class="eyebrow">DEVICE CAPABILITIES</p>
      <h1>Permission<br><span>Lab</span></h1>
      <p class="muted">Inspect permission status and run real device tests.</p>
    </section>

    <section class="panel">
      <div class="panel-head">
        <div><p class="eyebrow">01 / LOCATION</p><h2>Location access</h2></div>
        <span id="location-status" class="state">Checking</span>
      </div>
      <p class="muted">Request location access and read the device's current coordinates.</p>
      <div class="actions">
        <button id="location-permission">Check / Request</button>
        <button id="location-test" class="secondary">Run GPS test</button>
      </div>
      <pre id="location-result" class="result">No test run yet.</pre>
    </section>

    <section class="panel">
      <div class="panel-head">
        <div><p class="eyebrow">02 / CAMERA</p><h2>Camera access</h2></div>
        <span id="camera-status" class="state">Checking</span>
      </div>
      <p class="muted">Request camera permission and launch the device camera.</p>
      <div class="actions">
        <button id="camera-permission">Check / Request</button>
        <button id="camera-test" class="secondary">Run camera test</button>
      </div>
      <pre id="camera-result" class="result">No test run yet.</pre>
      <img id="photo-preview" alt="Captured photo preview" hidden>
    </section>

    <section class="panel">
      <div class="panel-head">
        <div><p class="eyebrow">03 / NOTIFICATIONS</p><h2>Notifications</h2></div>
        <span id="notification-status" class="state">Checking</span>
      </div>
      <p class="muted">Request notification permission and send a local test notification.</p>
      <div class="actions">
        <button id="notification-permission">Check / Request</button>
        <button id="notification-test" class="secondary">Send test</button>
      </div>
      <pre id="notification-result" class="result">No test run yet.</pre>
    </section>

    <section class="foot">
      <div>8PT8 · LOCAL DEVICE TESTS</div>
      <div>Permissions are requested only after you tap a test.</div>
    </section>
  </main>
`;

const byId = id => document.getElementById(id);
const show = (id, message) => { byId(id).textContent = message; };
const state = (id, value) => {
  const el = byId(id);
  el.textContent = value;
  el.className = 'state ' + (value === 'granted' ? 'granted' : value === 'denied' ? 'denied' : 'unknown');
};
const errorText = e => e?.message || String(e);

async function refreshStatuses() {
  try {
    const p = await Geolocation.checkPermissions();
    state('location-status', p.location || p.coarseLocation || 'prompt');
  } catch (e) { state('location-status', 'unavailable'); show('location-result', errorText(e)); }

  try {
    const p = await Camera.checkPermissions();
    state('camera-status', p.camera || 'prompt');
  } catch (e) { state('camera-status', 'unavailable'); show('camera-result', errorText(e)); }

  try {
    const p = await LocalNotifications.checkPermissions();
    state('notification-status', p.display || 'prompt');
  } catch (e) { state('notification-status', 'unavailable'); show('notification-result', errorText(e)); }
}

byId('location-permission').addEventListener('click', async () => {
  try {
    const p = await Geolocation.requestPermissions();
    state('location-status', p.location || p.coarseLocation || 'unknown');
    show('location-result', JSON.stringify(p, null, 2));
  } catch (e) { show('location-result', errorText(e)); }
});
byId('location-test').addEventListener('click', async () => {
  try {
    const p = await Geolocation.getCurrentPosition({ enableHighAccuracy: true, timeout: 15000 });
    show('location-result', `GPS TEST SUCCESS\nLatitude: ${p.coords.latitude}\nLongitude: ${p.coords.longitude}\nAccuracy: ${p.coords.accuracy} metres\nTimestamp: ${new Date(p.timestamp).toLocaleString()}`);
    await refreshStatuses();
  } catch (e) { show('location-result', `GPS TEST FAILED\n${errorText(e)}`); }
});

byId('camera-permission').addEventListener('click', async () => {
  try {
    const p = await Camera.requestPermissions({ permissions: ['camera'] });
    state('camera-status', p.camera || 'unknown');
    show('camera-result', JSON.stringify(p, null, 2));
  } catch (e) { show('camera-result', errorText(e)); }
});
byId('camera-test').addEventListener('click', async () => {
  try {
    const photo = await Camera.getPhoto({
      quality: 60,
      allowEditing: false,
      resultType: 'uri',
      source: 'CAMERA'
    });
    byId('photo-preview').src = photo.webPath;
    byId('photo-preview').hidden = false;
    show('camera-result', `CAMERA TEST SUCCESS\nFormat: ${photo.format}\nA photo was captured by the device camera.`);
    await refreshStatuses();
  } catch (e) { show('camera-result', `CAMERA TEST FAILED\n${errorText(e)}`); }
});

byId('notification-permission').addEventListener('click', async () => {
  try {
    const p = await LocalNotifications.requestPermissions();
    state('notification-status', p.display || 'unknown');
    show('notification-result', JSON.stringify(p, null, 2));
  } catch (e) { show('notification-result', errorText(e)); }
});
byId('notification-test').addEventListener('click', async () => {
  try {
    const p = await LocalNotifications.checkPermissions();
    if (p.display !== 'granted') {
      const requested = await LocalNotifications.requestPermissions();
      state('notification-status', requested.display || 'unknown');
      if (requested.display !== 'granted') {
        show('notification-result', 'Notification permission was not granted. Test not sent.');
        return;
      }
    }
    await LocalNotifications.schedule({
      notifications: [{
        title: '8PT8 permission test',
        body: 'Local notifications are working on this device.',
        id: 8178,
        schedule: { at: new Date(Date.now() + 1500) }
      }]
    });
    show('notification-result', 'TEST SCHEDULED\nA local notification should appear shortly.');
    await refreshStatuses();
  } catch (e) { show('notification-result', `NOTIFICATION TEST FAILED\n${errorText(e)}`); }
});

refreshStatuses();
