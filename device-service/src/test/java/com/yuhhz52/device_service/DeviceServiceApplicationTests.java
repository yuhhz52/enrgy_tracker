package com.yuhhz52.device_service;

import com.yuhhz52.device_service.entity.Device;
import com.yuhhz52.device_service.modal.DeviceType;
import com.yuhhz52.device_service.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestConstructor;

@Slf4j
@SpringBootTest
@RequiredArgsConstructor
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class DeviceServiceApplicationTests {

	public static final int NUMBER_OF_DEVICE = 200;
	public static final int USER = 10;

	private final DeviceRepository deviceRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void createDevice(){
		for(int i=0;i< NUMBER_OF_DEVICE; i++){
			var device = Device.builder()
					.name("Device "+i)
					.type(DeviceType.values()[i% DeviceType.values().length])
					.location("Location "+((i%3) +1))
					.userId((long) ((i%USER ) +1))
					.build();


			deviceRepository.save(device);
		}
		log.info("Device Repository has been populated with {} devices for {} users.", NUMBER_OF_DEVICE, USER);
	}

}
