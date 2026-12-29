
<h1>Flappy MZ-800 for Android</h1>

Android remake of <a href="https://en.wikipedia.org/wiki/Flappy">an old and famous game Flappy</a> originally written for 8-bit
<a href="https://en.wikipedia.org/wiki/Sharp_MZ">Sharp MZ-800</a> computer (CPU <a href="https://en.wikipedia.org/wiki/Zilog_Z80">Z80</a>).
<br>
This source code is based on a <a href="https://sourceforge.net/projects/flappy/">Java remake of Flappy</a>
originally disassembled and rewritten from Z80 machine code by <a href="http://www.8bit-times.eu/">Petr &#x160;lechta</a>.
<br>

<h2>Installation</h2>
  <p>The game has been published into Google Play Store under the name
  <a href="https://play.google.com/store/apps/details?id=net.panuska.tlappy.app.tv">Tlappy</a>. Go ahead and install the game (Android device version 5.0 and above).</p>

<h2>Differences from original</h2>
The code contains the original Flappy game with several improvements to reflect Android platform differences.
<ol>
  <li>Finger gestures simulate keyboard arrows (to move Flappy around)</li>
  <li>Finger tap simulates keyboard space bar (to throw a mushroom)</li>
  <li>Dedicated scene selector to skip scenes (requires password)</li>
  <li>Hi-score screen showing scores shared with other players</li>
  <li>Scene hints hosted in YouTube (recorded by <a href="http://www.petrdiblik.cz/flappy-stara-laska-nerezavi/">Petr Dibl&iacute;k</a>)</li>
</ol>

<h2>Code structure</h2>
The code is split into following modules:
<ul>
  <li><b>core</b> - contains the Java version of Flappy made by Petr &#x160;lechta
    <ul>
      <li>plain Java</li>
    </ul>
  </li>
  <li><b>mobile</b> - activities and other Android features
    <ul>
      <li>depends on <b>core</b></li>
      <li>plain Android</li>
      <li>stores/reads hi-scores over HTTPS (<b>ScoreServer</b> class)</li>
    </ul>
  </li>
  <li><b>application</b> - root module gathering application activities
    <ul>
      <li>depends on <b>mobile</b></li>
    </ul>
  </li>
  <li><b>test</b> - contains test activities
    <ul>
      <li>depends on <b>mobile</b></li>
      <li>to test multi-player score synchronization by hand: two emulators against an empty local score server (see
        <b>TestActivity</b>)</li>
      <li>FMI, see <a href="http://stackoverflow.com/questions/35502891/android-integration-test-of-a-distributed-application-best-practices">Android Integration Test of a Distributed Application (best practices)</a> in StackOverflow</li>
    </ul>
  </li>
  <li><b>backend</b> - players' hi-score storage
    <ul>
      <li><a href="https://cloud.google.com/appengine/">Google App Engine</a> hosts the backend app</li>
      <li><a href="https://cloud.google.com/endpoints/docs/frameworks/java/about-cloud-endpoints-frameworks">Endpoints Frameworks</a> to access the storage</li>
      <li>persisted in <a href="https://cloud.google.com/datastore/">Google Datastore</a></li>
      <li><a href="https://github.com/objectify/objectify">Objectify</a> to access Google Datastore</li>
      <li>hosted in <a href="https://console.cloud.google.com/">Google Cloud Platform</a></li>
    </ul>
  </li>
</ul>

<h2>Building and testing</h2>
Needs JDK 17 or newer and the Android SDK. Versions of the game and of all libraries are in
<code>gradle/libs.versions.toml</code>.
<ul>
  <li><code>gradlew :application:assembleDebug</code> - the game for a device or an emulator</li>
  <li><code>gradlew :application:bundleRelease</code> - the bundle for Google Play; signed when <code>keystore.properties</code>
    (<code>storeFile</code>, <code>storePassword</code>, <code>keyAlias</code>, <code>keyPassword</code>) is in the root folder</li>
  <li><code>gradlew :core:testDebugUnitTest :mobile:testDebugUnitTest</code> - tests of the game without a device: its
    rules, a recorded play of all 200 scenes, players' progress and sending of scores</li>
  <li><code>gradlew :backend:test</code> - tests of the score server</li>
  <li><code>gradlew :backend:runLocal</code> - the score server on this computer; build the game for it with
    <code>-PscoreServer=http://10.0.2.2:8080</code> (debug builds only) and run it in an emulator</li>
</ul>

<h2>What's new</h2>
See the <a href="CHANGELOG.md">list of changes</a>.

<h2>Privacy</h2>
See the <a href="PRIVACY.md">privacy policy</a>.

<h2>Contact</h2>
For feedback or bug reports, please, contact <a href="http://panuska.net">Petr Panu&#x161;ka</a>.
<br>
&copy; 2016 <a href="http://panuska.net">Petr Panu&#x161;ka</a>