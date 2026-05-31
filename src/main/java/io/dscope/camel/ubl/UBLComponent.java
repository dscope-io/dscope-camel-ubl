package io.dscope.camel.ubl;

import java.util.Map;

import org.apache.camel.spi.annotations.Component;
import org.apache.camel.support.DefaultComponent;

@Component("ubl")
public class UBLComponent extends DefaultComponent {

    @Override
    protected UBLEndpoint createEndpoint(String uri, String remaining, Map<String, Object> parameters) throws Exception {
        UBLEndpoint endpoint = new UBLEndpoint(uri, this);

        setProperties(endpoint, parameters);

        if (remaining != null && remaining.startsWith(UBLConfiguration.MARSHAL_PREFIX)) {
            endpoint.setMethodType(UBLConfiguration.MARSHAL_PREFIX);
        } else {
            endpoint.setMethodType(UBLConfiguration.UNMARSHAL_PREFIX);
        }

        return endpoint;
    }
}
