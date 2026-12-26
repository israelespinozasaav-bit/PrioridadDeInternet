name: Compilar Prioridad de Internet APK

on:
  push:
    branches: [ "main" ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Descargar código
        uses: actions/checkout@v4

      - name: Limpiar carpeta app y crear archivos reales
        run: |
          rm -rf app/src
          mkdir -p app/src/main/res/drawable
          mkdir -p app/src/main/res/layout
          mkdir -p app/src/main/java/com/prioridad/internet

          cat << 'EOF' > app/src/main/AndroidManifest.xml
          <?xml version="1.0" encoding="utf-8"?>
          <manifest xmlns:android="http://android.com">
              <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />
              <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
              <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
              <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
              <application
                  android:allowBackup="true"
                  android:icon="@drawable/ic_launcher_custom"
                  android:roundIcon="@drawable/ic_launcher_custom"
                  android:label="Prioridad de Internet"
                  android:supportsRtl="true"
                  android:theme="@style/Theme.Material3.Dark.NoActionBar">
                  <activity
                      android:name=".MainActivity"
                      android:exported="true">
                      <intent-filter>
                          <action android:name="android.intent.action.MAIN" />
                          <category android:name="android.intent.category.LAUNCHER" />
                      </intent-filter>
                  </activity>
                  <service
                      android:name=".PriorityVpnService"
                      android:exported="false"
                      android:foregroundServiceType="specialUse"
                      android:permission="android.permission.BIND_VPN_SERVICE">
                      <intent-filter>
                          <action android:name="android.net.VpnService" />
                      </intent-filter>
                      <property
                          android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
                          android:value="Local firewall VPN to restrict internet access per application" />
                  </service>
              </application>
          </manifest>
          EOF

          cat << 'EOF' > app/src/main/res/drawable/ic_launcher_custom.xml
          <?xml version="1.0" encoding="utf-8"?>
          <vector xmlns:android="http://android.com"
              android:width="108dp"
              android:height="108dp"
              android:viewportWidth="108"
              android:viewportHeight="108">
              <path
                  android:fillColor="#121417"
                  android:pathData="M24,6 L84,6 A18,18 0 0 1 102,24 L102,84 A18,18 0 0 1 84,102 L24,102 A18,18 0 0 1 6,84 L6,24 A18,18 0 0 1 24,6 Z" />
              <path
                  android:strokeColor="#00E676"
                  android:strokeWidth="3.5"
                  android:fillColor="#00000000"
                  android:pathData="M72,36 A18,18 0 1,0 72,72 A18,18 0 1,0 72,36 Z" />
              <path
                  android:strokeColor="#00E676"
                  android:strokeWidth="2.8"
                  android:fillColor="#00000000"
                  android:pathData="M54,54 L90,54 M72,36 L72,72 M72,36 C65,42 65,66 72,72 M72,36 C79,42 79,66 72,72" />
              <path
                  android:fillColor="#1B2E24"
                  android:strokeColor="#00E676"
                  android:strokeWidth="3.5"
                  android:pathData="M27,44 L47,44 A10,10 0 0 1 57,54 A10,10 0 0 1 47,64 L27,64 A10,10 0 0 1 17,54 A10,10 0 0 1 27,44 Z" />
              <path
                  android:fillColor="#00E676"
                  android:pathData="M46,48 A6,6 0 1,0 46,60 A6,6 0 1,0 46,48 Z" />
          </vector>
          EOF

          cat << 'EOF' > app/src/main/res/layout/activity_main.xml
          <?xml version="1.0" encoding="utf-8"?>
          <LinearLayout xmlns:android="http://android.com"
              android:layout_width="match_parent"
              android:layout_height="match_parent"
              android:background="#0F1115"
              android:orientation="vertical"
              android:padding="16dp">
              <LinearLayout
                  android:layout_width="match_parent"
                  android:layout_height="wrap_content"
                  android:gravity="center_vertical"
                  android:orientation="horizontal"
                  android:paddingBottom="12dp">
                  <ImageView
                      android:layout_width="36dp"
                      android:layout_height="36dp"
                      android:src="@drawable/ic_launcher_custom" />
                  <TextView
                      android:layout_width="0dp"
                      android:layout_height="wrap_content"
                      android:layout_marginStart="10dp"
                      android:layout_weight="1"
                      android:text="Prioridad de Internet"
                      android:textColor="#FFFFFF"
                      android:textSize="20sp"
                      android:textStyle="bold" />
                  <TextView
                      android:id="@+id/btnClear"
                      android:layout_width="wrap_content"
                      android:layout_height="wrap_content"
                      android:background="#1C2026"
                      android:paddingHorizontal="10dp"
                      android:paddingVertical="6dp"
                      android:text="Limpiar"
                      android:textColor="#00E676"
                      android:textSize="12sp" />
              </LinearLayout>
              <EditText
                  android:id="@+id/etSearch"
                  android:layout_width="match_parent"
                  android:layout_height="46dp"
                  android:background="#1A1D24"
                  android:hint="Buscar aplicación..."
                  android:inputType="text"
                  android:maxLines="1"
                  android:paddingHorizontal="14dp"
                  android:textColor="#FFFFFF"
                  android:textColorHint="#8A94A6"
                  android:textSize="14sp" />
              <Button
                  android:id="@+id/btnToggleVpn"
                  android:layout_width="match_parent"
                  android:layout_height="52dp"
                  android:layout_marginTop="12dp"
                  android:backgroundTint="#00E676"
                  android:text="ACTIVAR PRIORIDAD (0 apps)"
                  android:textColor="#0A0E12"
                  android:textSize="14sp"
                  android:textStyle="bold" />
              <TextView
                  android:id="@+id/tvSubtitle"
                  android:layout_width="match_parent"
                  android:layout_height="wrap_content"
                  android:gravity="center"
                  android:paddingTop="6dp"
                  android:paddingBottom="10dp"
                  android:text="Solo las aplicaciones activadas abajo tendrán acceso a Internet"
                  android:textColor="#8A94A6"
                  android:textSize="12sp" />
              <androidx.recyclerview.widget.RecyclerView
                  android:id="@+id/recyclerApps"
                  android:layout_width="match_parent"
                  android:layout_height="0dp"
                  android:layout_weight="1" />
              <TextView
                  android:id="@+id/tvStatus"
                  android:layout_width="match_parent"
                  android:layout_height="wrap_content"
                  android:background="#161920"
                  android:gravity="center"
                  android:padding="8dp"
                  android:text="Estado: Detenido"
                  android:textColor="#A0AAB8"
                  android:textSize="12sp" />
          </LinearLayout>
          EOF

          cat << 'EOF' > app/src/main/res/layout/item_app.xml
          <?xml version="1.0" encoding="utf-8"?>
          <LinearLayout xmlns:android="http://android.com"
              android:layout_width="match_parent"
              android:layout_height="wrap_content"
              android:layout_marginBottom="8dp"
              android:background="#181B22"
              android:gravity="center_vertical"
              android:orientation="horizontal"
              android:padding="12dp">
              <ImageView
                  android:id="@+id/ivAppIcon"
                  android:layout_width="42dp"
                  android:layout_height="42dp" />
              <LinearLayout
                  android:layout_width="0dp"
                  android:layout_height="wrap_content"
                  android:layout_marginStart="12dp"
                  android:layout_weight="1"
                  android:orientation="vertical">
                  <TextView
                      android:id="@+id/tvAppName"
                      android:layout_width="wrap_content"
                      android:layout_height="wrap_content"
                      android:ellipsize="end"
                      android:maxLines="1"
                      android:textColor="#FFFFFF"
                      android:textSize="15sp"
                      android:textStyle="bold" />
                  <TextView
                      android:id="@+id/tvAppState"
                      android:layout_width="wrap_content"
                      android:layout_height="wrap_content"
                      android:text="Bloqueada al activar"
                      android:textColor="#7D8594"
