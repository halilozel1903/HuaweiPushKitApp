# Huawei Push Kit App

[![CI](https://github.com/halilozel1903/HuaweiPushKitApp/actions/workflows/ci.yml/badge.svg)](https://github.com/halilozel1903/HuaweiPushKitApp/actions/workflows/ci.yml)
![Kotlin 2.5](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![Push Kit 6.13](https://img.shields.io/badge/HMS%20Push%20Kit-6.13-C7000B?logo=huawei&logoColor=white)

A step by step example of [HUAWEI Push Kit](https://developer.huawei.com/consumer/en/hms/huawei-pushkit/) in Kotlin: an app that receives notifications on phones without Google services, and a command line tool that sends them.

![A console or a server sends messages through Push Kit to Android, iOS and the web](photos/huawei-push-kit-doc.jpeg)

| The app | A notification arrives | In the notification shade |
| :---: | :---: | :---: |
| <img src="photos/app.png" width="240" alt="Buttons for the token, a topic and push messages"> | <img src="photos/huaweiPushScreen1.png" width="240" alt="The notification appears over the app"> | <img src="photos/huaweiPushScreen2.png" width="240" alt="The notification in the notification shade"> |

The app on the left is today's version. The notifications are from the first version, on a phone with HMS Core.

## What the app does

- **Token**: asks Push Kit for the address of this phone, shows it and can delete it again
- **Topics**: subscribes to a topic, so that one message reaches every phone that did the same
- **Delivery**: turns push messages off and on
- **Messages**: lists what has arrived, also when the notification is long gone

[`MainActivity`](app/src/main/java/com/halil/ozel/huaweipushkitapp/MainActivity.kt) has the requests. [`HuaweiPushService`](app/src/main/java/com/halil/ozel/huaweipushkitapp/HuaweiPushService.kt) receives the messages:

| Message | What happens |
| --- | --- |
| Notification message, app in the background | Push Kit shows it |
| Notification message, app on the screen | The service gets it and shows it |
| Data message | The service always gets it and decides. `channel_id` picks one of the two channels of the app. |

## Set it up

You need a phone with HMS Core and a free Huawei developer account. The app builds without the steps below, but Huawei gives it no token until it belongs to a project.

**1. Create a project and an app** in [AppGallery Connect](https://developer.huawei.com/consumer/en/service/josp/agc/index.html). [HuaweiMapKitApp](https://github.com/halilozel1903/HuaweiMapKitApp#set-it-up) shows these steps with pictures. Use a package name of your own, and put the same one into `applicationId` in [`app/build.gradle`](app/build.gradle).

**2. Turn on Push Kit** under **Manage APIs**, and then again on the page of Push Kit.

<img src="photos/huawei-push-kit.png" width="600" alt="The switch of Push Kit is on">

**3. Choose where the data is stored.** The command line tool uses Germany unless you say otherwise.

<img src="photos/huawei-push-kit-location.png" width="600" alt="Germany as the data storage location">

**4. Add the fingerprint of your signing key** to the app information. This prints the SHA-256 of the debug key:

```bash
./gradlew :app:signingReport
```

**5. Download `agconnect-services.json`** from the same page into the `app` folder. It holds the secrets of your project and is in `.gitignore`, so it stays on your computer.

**6. Run the app**, allow notifications and tap **Refresh token**:

```bash
git clone https://github.com/halilozel1903/HuaweiPushKitApp.git
cd HuaweiPushKitApp
./gradlew installDebug
```

## Send a message

### From the console

On the page of Push Kit, write a notification and choose **Test effect**. It asks for the token that the app shows.

<img src="photos/huawei-push-kit-sample.png" width="600" alt="Writing a notification in the console">

### From the command line

`push-cli` uses the server API of Push Kit. Put the values of your project into environment variables, so that they don't end up in the history of your shell or in a file:

```bash
export HUAWEI_APP_ID=...
export HUAWEI_APP_SECRET=...
export HUAWEI_PUSH_TOKEN=...

./gradlew -q :push-cli:run --args="notify --title Hi --body Hello"
./gradlew -q :push-cli:run --args="data --title Hi --text Hello --channel channel_1"
./gradlew -q :push-cli:run --args="topic --topic weather --title Rain --text 'Take an umbrella'"
```

| Command | Sends |
| --- | --- |
| `notify` | a notification message to one phone |
| `data` | a data message to one phone |
| `topic` | either of them to all subscribers: a notification with `--body`, data with `--text` |
| `token` | nothing. It prints an access token for your own requests. |

`--validate-only` checks a message without delivering it, and `--region china` switches the server. `./gradlew :push-cli:test` runs the tests, which need no account.

### With Postman

The same three requests are in [this Postman collection](https://gist.github.com/halilozel1903/a9bc9c09bd00ac490fbb26d4ffeefa38). Fill in your app ID, secret and token.

## More

- [Push Kit documentation](https://developer.huawei.com/consumer/en/doc/development/HMSCore-Guides/android-sdk-introduction-0000001050158633)
- [Push Kit codelab](https://developer.huawei.com/consumer/en/codelab/HMSPushKit/)

## Support

If this project helped you, you can [buy me a coffee](https://www.buymeacoffee.com/halilozel1903).

## License

MIT, see [LICENSE](LICENSE).
