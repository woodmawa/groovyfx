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
                currencyField(currencyCode: "GBP", locale: Locale.UK) { cf ->
                    cf.setTypedValue(new BigDecimal("1234.50"))
                }

                label("USD:")
                currencyField(currencyCode: "USD", locale: Locale.US) { cf ->
                    cf.setTypedValue(new BigDecimal("9876.00"))
                }

                label("EUR:")
                currencyField(currencyCode: "EUR", locale: Locale.GERMANY) { cf ->
                    cf.setTypedValue(new BigDecimal("500.00"))
                }

                label("No symbol (showSymbol=false):")
                currencyField(currencyCode: "USD", showSymbol: false) { cf ->
                    cf.setTypedValue(new BigDecimal("42.00"))
                }
            }
        }
    }

    primaryStage.show()
}
