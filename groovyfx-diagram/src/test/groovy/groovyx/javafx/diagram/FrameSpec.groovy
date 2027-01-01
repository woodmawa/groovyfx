/*
 * SPDX-License-Identifier: Apache-2.0
 */
package groovyx.javafx.diagram

/** The rule that matters most for sequence diagrams: a frame never gets between you and what is under it. */
class FrameSpec extends DiagramSpec {

    def "a click inside a frame selects the shape underneath, even though the frame is in front"() {
        given:
        shape('box', 200, 200)
        frame('alt', 100, 100, 400, 300)

        when: click(250, 230)
        then: chosen == ['box']
    }

    def "a frame is picked up by its border or its title, not its empty inside"() {
        given: frame('alt', 100, 100, 400, 300)

        when: click(x, y)
        then: chosen == expected

        where:
        x   | y   || expected
        100 | 250 || ['alt']
        500 | 250 || ['alt']
        300 | 400 || ['alt']
        112 | 110 || ['alt']
        300 | 250 || []
    }

    def "dragging inside an empty part of a frame draws a selection box instead of moving the frame"() {
        given:
        def alt = frame('alt', 100, 100, 400, 300)
        shape('box', 200, 200)

        when: drag(150, 150, 350, 300)

        then:
        chosen == ['box']
        at(alt) == [100, 100, 400, 300]
    }

    def "a shape under a frame can be dragged, and the frame stays"() {
        given:
        def box = shape('box', 200, 200)
        def alt = frame('alt', 100, 100, 400, 300)

        when: drag(250, 230, 300, 270)

        then:
        at(box)[0..1] == [250, 240]
        at(alt)[0..1] == [100, 100]
    }

    def "a connector reaches a shape under a frame that was widened over it, and the target lights up on the way"() {
        given:
        def from = shape('from', 20, 200)
        def under = shape('under', 400, 200)
        def alt = frame('alt', 150, 100, 150, 300)

        when: "the frame is widened over the shape"
        click(300, 250)
        drag(300, 250, 600, 250)

        then:
        at(alt) == [150, 100, 450, 300]
        alt.covers(450, 230, 0)

        when: "and a connector is drawn to it through the frame"
        fx { surface.armConnect() }
        press(70, 230)
        moveTo(300, 230)

        then: "inside the frame, over nothing, there is no target"
        surface.overlay.highlighted == null

        when: moveTo(450, 230)
        then: surface.overlay.highlighted.is(under)

        when: release(450, 230)
        then:
        surface.connectors.size() == 1
        surface.connectors[0].source.is(from)
        surface.connectors[0].target.is(under)
        surface.overlay.highlighted == null
    }

    def "something thinner than a click can still be reached under a frame"() {
        given: "a shape that is only a line down the middle, as a lifeline is"
        def thin = new DiagramShape(400, 100, 80, 400) {
            boolean covers(double x, double y, double tolerance) { Math.abs(x - 440) <= 1 + tolerance && y >= 100 && y <= 500 }
            boolean hits(double x, double y, double tolerance) { covers(x, y, tolerance) }
        }
        fx { surface.load(thin) }
        frame('alt', 300, 150, 300, 200)

        expect:
        surface.connectableAt(443, 250).is(thin)
        surface.connectableAt(420, 250) == null
    }

    def "JavaFX also looks through the frame, so a control under it still works"() {
        given: frame('alt', 100, 100, 400, 300)
        expect: surface.shapes[0].mouseTransparent
    }

    def "a drop inside a frame names the shape underneath and the frames around it"() {
        given:
        def box = shape('box', 200, 200)
        frame('outer', 50, 50, 500, 400)
        frame('inner', 100, 100, 400, 300)
        def drops = []
        surface.onDrop = { drops << it; null }

        when: fx { surface.dropAt('thing', 250, 230); surface.dropAt('thing', 60, 300) }

        then:
        drops[0].target.is(box)
        drops[0].frames*.id == ['outer', 'inner']
        drops[1].target == null
        drops[1].frames*.id == ['outer']
    }

    def "a drop target lights up only if the application says it is one"() {
        given:
        def box = shape('box', 200, 200)
        frame('alt', 100, 100, 400, 300)

        when: fx { surface.gestures.aimDrop('thing', box.centre, null) }
        then: surface.overlay.highlighted == null

        when:
        surface.dropRule = { it.data == 'thing' }
        fx { surface.gestures.aimDrop('thing', box.centre, null) }
        then: surface.overlay.highlighted.is(box)
    }
}
