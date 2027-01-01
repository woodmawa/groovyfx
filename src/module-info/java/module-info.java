import groovyx.javafx.beans.FXBindableASTTransformation;

@SuppressWarnings("JavaModuleNaming")
module org.groovyfx {
    requires  org.apache.groovy;

    requires transitive javafx.base;
    requires transitive javafx.graphics;
    requires transitive javafx.controls;
    requires transitive javafx.fxml;
    requires transitive javafx.web;
    requires transitive javafx.media;
    requires transitive javafx.swing;

    exports groovyx.javafx;
    exports groovyx.javafx.beans;
    exports groovyx.javafx.builder;
    exports groovyx.javafx.components;
    exports groovyx.javafx.components.action;
    exports groovyx.javafx.components.palette;
    exports groovyx.javafx.spi;
    exports groovyx.javafx.appsupport;

    opens groovyx.javafx to javafx.graphics, javafx.fxml, org.apache.groovy;
    opens groovyx.javafx.beans to org.apache.groovy;
    opens groovyx.javafx.builder to org.apache.groovy;
    opens groovyx.javafx.components to javafx.graphics, javafx.fxml, org.apache.groovy;
    opens groovyx.javafx.components.palette to org.apache.groovy;
    opens groovyx.javafx.appsupport to org.apache.groovy;

    provides org.codehaus.groovy.transform.ASTTransformation
            with FXBindableASTTransformation;
}