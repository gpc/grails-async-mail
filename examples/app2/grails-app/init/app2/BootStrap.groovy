package app2

import groovy.transform.CompileStatic

@CompileStatic
class BootStrap {

    GreenMailService greenMailService

    def init = {
        greenMailService.start()
    }
}
