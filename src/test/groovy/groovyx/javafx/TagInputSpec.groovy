package groovyx.javafx

import groovyx.javafx.components.TagInput
import spock.lang.Specification

class TagInputSpec extends Specification {

    def "TagInput has correct style class"() {
        when:
        def ti = new TagInput()

        then:
        ti.styleClass.contains('groovyfx-tag-input')
    }

    def "starts with no tags"() {
        when:
        def ti = new TagInput()

        then:
        ti.tags.isEmpty()
    }

    def "addTag adds a tag"() {
        given:
        def ti = new TagInput()

        when:
        ti.addTag('Groovy')

        then:
        ti.tags.size() == 1
        ti.tags[0] == 'Groovy'
    }

    def "addTag ignores duplicates"() {
        given:
        def ti = new TagInput()

        when:
        ti.addTag('Groovy')
        ti.addTag('Groovy')

        then:
        ti.tags.size() == 1
    }

    def "removeTag removes a tag"() {
        given:
        def ti = new TagInput()
        ti.addTag('Alpha')
        ti.addTag('Beta')

        when:
        ti.removeTag('Alpha')

        then:
        ti.tags.size() == 1
        ti.tags[0] == 'Beta'
    }

    def "placeholder is configurable"() {
        given:
        def ti = new TagInput()

        when:
        ti.setPlaceholder('Enter tags...')

        then:
        ti.placeholder == 'Enter tags...'
    }

    def "multiple tags can be added"() {
        given:
        def ti = new TagInput()

        when:
        ['Java', 'Groovy', 'JavaFX'].each { ti.addTag(it) }

        then:
        ti.tags.size() == 3
        ti.tags.containsAll(['Java', 'Groovy', 'JavaFX'])
    }

    def "maxTags defaults to -1 (unlimited)"() {
        when:
        def ti = new TagInput()

        then:
        ti.maxTags == -1
    }

    def "maxTags limits tag count"() {
        given:
        def ti = new TagInput()
        ti.setMaxTags(2)

        when:
        ti.addTag('A')
        ti.addTag('B')
        ti.addTag('C')  // should be rejected

        then:
        ti.tags.size() == 2
    }

    def "allowDuplicates defaults to false"() {
        when:
        def ti = new TagInput()

        then:
        ti.allowDuplicates == false
    }

    def "allowDuplicates=true permits duplicate tags"() {
        given:
        def ti = new TagInput()
        ti.setAllowDuplicates(true)

        when:
        ti.addTag('Groovy')
        ti.addTag('Groovy')

        then:
        ti.tags.size() == 2
    }

    def "suggestions list starts empty"() {
        when:
        def ti = new TagInput()

        then:
        ti.suggestions.isEmpty()
    }

    def "suggestions list is mutable"() {
        given:
        def ti = new TagInput()

        when:
        ti.suggestions.addAll(['Java', 'Groovy', 'Kotlin'])

        then:
        ti.suggestions.size() == 3
    }
}
