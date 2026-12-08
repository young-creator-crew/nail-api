package school.sptech.nail_api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.boot.SpringApplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

/** Verifica o repasse dos argumentos para o inicializador do Spring Boot. */
class NailApiApplicationTest {
    @Test
    void canBeInstantiatedAsASpringConfiguration() {
        var beans = new DefaultListableBeanFactory();
        beans.registerBeanDefinition("application", new RootBeanDefinition(NailApiApplication.class));
        assertThat(beans.getBean(NailApiApplication.class)).isNotNull();
    }

    @Test
    void startsSpringWithTheProvidedArguments() {
        String[] arguments = {"--server.port=0"};
        try (var spring = mockStatic(SpringApplication.class)) {
            NailApiApplication.main(arguments);
            spring.verify(() -> SpringApplication.run(NailApiApplication.class, arguments));
        }
    }
}
