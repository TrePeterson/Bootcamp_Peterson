# Bikini Bottom Food Shops

A Java 17 point-of-sale application for the Krusty Krab and the Chum Bucket. The Swing and console versions share a menu, pricing rules and receipt writer. Both support custom orders, pickup and delivery.

Choose a storefront to browse **combos**, **Burgers**, **Sides**, or **Drinks**. Each combo bundles a customizable dish, one main side and a small drink. The order bar shows the current total. **View cart** opens the order for editing.

To order a Classic Krabby Patty without lettuce, choose **Burgers → Customize**, then set **Lettuce** to **None**. To add an ingredient, pick a group and choose from up to five options. **Recipe options** includes buns, preparation and included sides. Burgers come in one standard portion. A plain build-your-own starts at $3.50.

The **Pickup** or **Delivery** button in the top right changes the order method. Selecting delivery requires an address. After payment, click the restaurant's receipt notification to view or print the itemized order. **Settings** offers larger text, high contrast and reduced motion. Reduced motion keeps the green confirmation text and turns off the screen flash. Preferences are saved in `shop-settings.properties` beside the receipts folder.

## Open and run in IntelliJ IDEA

1. Choose **Open** and select the project folder containing `bikini-bottom-food-shops.iml`.
2. Select **Bikini Bottom Food Shops** for the graphical app or **Bikini Bottom Console** for the numbered menu, then click **▶ Run**.
3. In the console, type `1` for **New order** and press **Enter**. Choose a restaurant, add items and select **Checkout** to review and confirm. The entry points are `src/shop/ShopApp.java` and `src/shop/ConsoleApp.java`.

The console uses a different border and heading palette for each restaurant. Set the `NO_COLOR` environment variable or add `-Dshop.color=false` to the console run configuration’s VM options to use plain text borders.

The project uses Java 17. If IntelliJ asks for an SDK on a different computer, select a local JDK 17 under **File → Project Structure → Project SDK**. The run configuration uses the project folder as its working directory so the app can find the storefront photos and save new receipts.

## Open and run in VS Code on Windows

1. If you downloaded the ZIP, extract it first. In VS Code, choose **File → Open Folder** and open the folder containing `run.ps1`, `src` and `.vscode`.
2. Press **Ctrl+Shift+B**. The **Run Bikini Bottom Food Shops** task compiles the Java source and opens the Swing window. A JDK 17 or later is required. The task looks in `JAVA_HOME`, on the PATH and under your Windows user profile's `.jdks` folder.
3. To run changed code, exit the app and press **Ctrl+Shift+B** again.

The same task can be started from the VS Code PowerShell terminal:

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\run.ps1
```

Add `-Console` to this command to run the numbered menu. If Windows flags the downloaded script, right-click the downloaded ZIP, choose **Properties → Unblock** if available, then extract it again. For a quick graphical demo from the release ZIP, use a Java 17+ terminal in the project folder and run `java -jar Bikini-Bottom-Food-Shops.jar`.

## Try a $10.05 order

1. Choose **The Krusty Krab** and open **Burgers → Double Krabby Patty**. The recipe starts with extra Krabby Patty and extra cheddar. Add it to your cart for **$6.05**.
2. Add a medium Kelp Shake ($2.50) and Kelp Fries ($1.50).
3. Check the **$10.05** total and the toppings, then confirm. The app writes a text receipt to the `receipts` folder under the working directory.
4. Choose **Chum Bucket** and try a side-only order of Chum Tots ($1.50). Each restaurant starts with a fresh order. Canceling discards the active order.

## Storefront pictures

The city and restaurant screens share the same picture for each venue. Use **Change photo** on a storefront to choose a PNG or JPG from your computer, or paste a copied picture. The app also accepts replacement PNG files at `resources/shop/images/krusty-krab.png` and `resources/shop/images/chum-bucket.png` under its working directory. Restart after editing these files manually. If a picture is missing, the screen displays an illustrated storefront. The Chum Bucket portrait fits inside its card.

## Pricing

| Selection | Small | Medium | Large |
| --- | ---: | ---: | ---: |
| Entrée base before toppings | $3.50 | $7.50 | $9.50 |
| First portion of each protein | $1.00 | $2.00 | $3.00 |
| Additional charge for extra protein | $0.50 | $1.00 | $1.50 |
| First portion of each cheese | $0.75 | $1.50 | $2.25 |
| Additional charge for extra cheese | $0.30 | $0.60 | $0.90 |
| Drink | $2.00 | $2.50 | $3.00 |

The Small column gives the standard burger price. Chumsticks, Chum Nuggets and drinks also offer Medium and Large.

A main side costs $1.50. Regular toppings, condiments, included accompaniments and special preparation are free. The listed signature price includes its recipe toppings. An order can contain only a drink or side. Checkout requires at least one item. Receipt names use `yyyyMMdd-HHmmss.txt`. Orders confirmed in the same second get separate files.

## Run the checks

From the project folder, run the command below to compile the app and test menu pricing, orders and receipts for both restaurants. The checks use a temporary receipt directory.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\run.ps1 -Test
```

## How the Java classes fit together

![Bikini Bottom food shops UML class diagram](docs/classes.svg)

`Restaurant` holds each venue's `Menu` and its three `Signature` recipes. During initialization, `SignatureFactory.forRestaurant(...)` selects the venue's concrete factory, which builds recipes using that venue's menu. `EntreeBuilder` starts with a selected `Signature` and uses it to create a customized `Entree`.

`Combo`, `Entree`, `Drink` and `Side` each implement `MenuItem`. `Order` calls the same pricing method on each item, adds up the prices in cents and builds the itemized summary. `ReceiptWriter` saves a confirmed order as a text file.

[Editable UML](docs/classes.mmd) · [Both restaurant menus](docs/menu.md) · [Ten-minute demo guide](docs/demo.md) · [GitHub repository and project board setup](docs/github.md)

