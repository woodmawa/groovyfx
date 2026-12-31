package demo.components

import groovyx.javafx.GroovyFX

import java.util.Locale

GroovyFX.start { primaryStage ->
    primaryStage.title = "CurrencyField Demo"
    primaryStage.width  = 400
    primaryStage.height = 280

    stage(primaryStage) {
        scene {
            vbox(spacing: 14, padding: 20) {

                label("CurrencyField", style: "-fx-font-size: 16; -fx-font-weight: bold;")
                label("Focus the field to edit; click away to format.", style: "-fx-text-fill: gray;")

                separator()

                label("GBP (default):")
                currencyField(1234.50, currencyCode: "GBP", locale: Locale.UK)

                label("USD:")
                currencyField(9876.00, currencyCode: "USD", locale: Locale.US)

                label("EUR:")
                currencyField(500.00, currencyCode: "EUR", locale: Locale.GERMANY)

                label("No symbol (showSymbol=false):")
                currencyField(42.00, currencyCode: "USD", showSymbol: false)
            }
        }
    }

    primaryStage.show()
}
