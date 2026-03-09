/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License")
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package groovyx.javafx.builder

import groovy.util.Factory
import groovyx.javafx.canvas.*
import groovyx.javafx.factory.*
import javafx.scene.chart.*
import javafx.scene.effect.*
import javafx.scene.shape.*
import javafx.scene.text.Text
import javafx.scene.transform.*

/**
 * Trait providing shape, transform, effect, chart, and canvas factory registrations.
 */
trait VisualRegistrations {

    abstract void registerFactory(String name, Factory factory)
    abstract void safeRegisterFactory(String name, Factory factory)

    void registerShapes() {
        registerFactory "arc", new ShapeFactory(Arc)
        registerFactory "circle", new ShapeFactory(Circle)
        registerFactory "cubicCurve", new ShapeFactory(CubicCurve)
        registerFactory "ellipse", new ShapeFactory(Ellipse)
        registerFactory "line", new ShapeFactory(Line)
        registerFactory "polygon", new ShapeFactory(Polygon)
        registerFactory "polyline", new ShapeFactory(Polyline)
        registerFactory "quadCurve", new ShapeFactory(QuadCurve)
        registerFactory "rectangle", new ShapeFactory(Rectangle)
        registerFactory "svgPath", new ShapeFactory(SVGPath)

        PathFactory pathFactory = new PathFactory(Path)
        registerFactory "path", pathFactory

        pathFactory.registerFactory "arcTo", new PathElementFactory(ArcTo)
        pathFactory.registerFactory "closePath", new PathElementFactory(ClosePath)
        pathFactory.registerFactory "cubicCurveTo", new PathElementFactory(CubicCurveTo)
        pathFactory.registerFactory "hLineTo", new PathElementFactory(HLineTo)
        pathFactory.registerFactory "lineTo", new PathElementFactory(LineTo)
        pathFactory.registerFactory "moveTo", new PathElementFactory(MoveTo)
        pathFactory.registerFactory "quadCurveTo", new PathElementFactory(QuadCurveTo)
        pathFactory.registerFactory "vLineTo", new PathElementFactory(VLineTo)

        registerFactory "text", new TextFactory(Text)

        registerFactory "linearGradient", new LinearGradientFactory()
        registerFactory "radialGradient", new RadialGradientFactory()
        registerFactory "stop", new StopFactory()
        registerFactory "fill", new FillFactory()
        registerFactory "stroke", new StrokeFactory()
    }

    void registerTransforms() {
        registerFactory "affine", new TransformFactory(Affine)
        registerFactory "rotate", new TransformFactory(Rotate)
        registerFactory "scale", new TransformFactory(Scale)
        registerFactory "shear", new TransformFactory(Shear)
        registerFactory "translate", new TransformFactory(Translate)
    }

    void registerEffects() {
        // Dummy node for attaching child effects
        registerFactory "effect", new EffectFactory(Effect)

        registerFactory "blend", new EffectFactory(Blend)
        registerFactory "bloom", new EffectFactory(Bloom)
        registerFactory "boxBlur", new EffectFactory(BoxBlur)
        registerFactory "colorAdjust", new EffectFactory(ColorAdjust)
        registerFactory "colorInput", new EffectFactory(ColorInput)
        registerFactory "displacementMap", new EffectFactory(DisplacementMap)
        registerFactory "dropShadow", new EffectFactory(DropShadow)
        registerFactory "gaussianBlur", new EffectFactory(GaussianBlur)
        registerFactory "glow", new EffectFactory(Glow)
        registerFactory "imageInput", new EffectFactory(ImageInput)
        registerFactory "innerShadow", new EffectFactory(InnerShadow)
        registerFactory "lighting", new EffectFactory(Lighting)
        registerFactory "motionBlur", new EffectFactory(MotionBlur)
        registerFactory "perspectiveTransform", new EffectFactory(PerspectiveTransform)
        registerFactory "reflection", new EffectFactory(Reflection)
        registerFactory "sepiaTone", new EffectFactory(SepiaTone)
        registerFactory "shadow", new EffectFactory(Shadow)

        registerFactory "topInput", new EffectFactory(EffectWrapper)
        registerFactory "bottomInput", new EffectFactory(EffectWrapper)
        registerFactory "bumpInput", new EffectFactory(EffectWrapper)
        registerFactory "contentInput", new EffectFactory(EffectWrapper)
        registerFactory "distant", new EffectFactory(Light.Distant)
        registerFactory "point", new EffectFactory(Light.Point)
        registerFactory "spot", new EffectFactory(Light.Spot)
    }

    void registerCharts() {
        registerFactory "pieChart", new PieChartFactory(PieChart)
        registerFactory "lineChart", new XYChartFactory(LineChart)
        registerFactory "areaChart", new XYChartFactory(AreaChart)

        registerFactory "stackedAreaChart", new XYChartFactory(StackedAreaChart)
        registerFactory "bubbleChart", new XYChartFactory(BubbleChart)
        registerFactory "barChart", new XYChartFactory(BarChart)
        registerFactory "stackedBarChart", new XYChartFactory(StackedBarChart)
        registerFactory "scatterChart", new XYChartFactory(ScatterChart)

        registerFactory "numberAxis", new AxisFactory(NumberAxis)
        registerFactory "categoryAxis", new AxisFactory(CategoryAxis)
        registerFactory "series", new XYSeriesFactory(XYChart.Series)
    }

    void registerCanvas() {
        CanvasFactory cf = new CanvasFactory()
        registerFactory "canvas", cf

        cf.registerFactory "appendSVGPath", new CanvasOperationFactory(AppendSVGPathOperation)
        cf.registerFactory "applyEffect", new CanvasOperationFactory(ApplyEffectOperation)
        cf.registerFactory "arc", new CanvasOperationFactory(ArcOperation)
        cf.registerFactory "arcTo", new CanvasOperationFactory(ArcToOperation)
        cf.registerFactory "path", new CanvasOperationFactory(BeginPathOperation)
        cf.registerFactory "bezierCurveTo", new CanvasOperationFactory(BezierCurveToOperation)
        cf.registerFactory "clearRect", new CanvasOperationFactory(ClearRectOperation)
        cf.registerFactory "clip", new CanvasOperationFactory(ClipOperation)
        cf.registerFactory "closePath", new CanvasOperationFactory(ClosePathOperation)
        cf.registerFactory "drawImage", new CanvasOperationFactory(DrawImageOperation)
        cf.registerFactory "effect", new CanvasOperationFactory(SetEffectOperation)
        cf.registerFactory "fillPath", new CanvasOperationFactory(FillOperation)
        cf.registerFactory "fill", new CanvasOperationFactory(SetFillOperation)
        cf.registerFactory "fillArc", new CanvasOperationFactory(FillArcOperation)
        cf.registerFactory "fillOval", new CanvasOperationFactory(FillOvalOperation)
        cf.registerFactory "fillPolygon", new CanvasOperationFactory(FillPolygonOperation)
        cf.registerFactory "fillRect", new CanvasOperationFactory(FillRectOperation)
        cf.registerFactory "fillRoundRect", new CanvasOperationFactory(FillRoundRectOperation)
        cf.registerFactory "fillRule", new CanvasOperationFactory(SetFillRuleOperation)
        cf.registerFactory "fillText", new CanvasOperationFactory(FillTextOperation)
        cf.registerFactory "font", new CanvasOperationFactory(SetFontOperation)
        cf.registerFactory "globalAlpha", new CanvasOperationFactory(SetGlobalAlphaOperation)
        cf.registerFactory "globalBlendMode", new CanvasOperationFactory(SetGlobalBlendModeOperation)
        cf.registerFactory "lineCap", new CanvasOperationFactory(SetLineCapOperation)
        cf.registerFactory "lineJoin", new CanvasOperationFactory(SetLineJoinOperation)
        cf.registerFactory "lineTo", new CanvasOperationFactory(LineToOperation)
        cf.registerFactory "lineWidth", new CanvasOperationFactory(SetLineWidthOperation)
        cf.registerFactory "miterLimit", new CanvasOperationFactory(SetMiterLimitOperation)
        cf.registerFactory "moveTo", new CanvasOperationFactory(MoveToOperation)
        cf.registerFactory "quadraticCurveTo", new CanvasOperationFactory(QuadraticCurveToOperation)
        cf.registerFactory "rect", new CanvasOperationFactory(RectOperation)
        cf.registerFactory "restore", new CanvasOperationFactory(RestoreOperation)
        cf.registerFactory "rotate", new CanvasOperationFactory(RotateOperation)
        cf.registerFactory "save", new CanvasOperationFactory(SaveOperation)
        cf.registerFactory "scale", new CanvasOperationFactory(ScaleOperation)
        cf.registerFactory "stroke", new CanvasOperationFactory(SetStrokeOperation)
        cf.registerFactory "strokePath", new CanvasOperationFactory(StrokeOperation)
        cf.registerFactory "strokeArc", new CanvasOperationFactory(StrokeArcOperation)
        cf.registerFactory "strokeLine", new CanvasOperationFactory(StrokeLineOperation)
        cf.registerFactory "strokeOval", new CanvasOperationFactory(StrokeOvalOperation)
        cf.registerFactory "strokePolygon", new CanvasOperationFactory(StrokePolygonOperation)
        cf.registerFactory "strokePolyline", new CanvasOperationFactory(StrokePolylineOperation)
        cf.registerFactory "strokeRect", new CanvasOperationFactory(StrokeRectOperation)
        cf.registerFactory "strokeRoundRect", new CanvasOperationFactory(StrokeRoundRectOperation)
        cf.registerFactory "strokeText", new CanvasOperationFactory(StrokeTextOperation)
        cf.registerFactory "textAlign", new CanvasOperationFactory(SetTextAlignOperation)
        cf.registerFactory "textBaseline", new CanvasOperationFactory(SetTextBaselineOperation)
        cf.registerFactory "setTransform", new CanvasOperationFactory(SetTransformOperation)
        cf.registerFactory "transform", new CanvasOperationFactory(TransformOperation)
        cf.registerFactory "translate", new CanvasOperationFactory(TranslateOperation)
        cf.registerFactory "operation", new CanvasClosureOperationFactory(ClosureOperation)

        DrawFactory df = new DrawFactory()
        registerFactory "draw", df
        df.childFactories = cf.childFactories
    }
}
