package com.rt.SpringBoot2.cntrl;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;



	
	@RestController
	public class AddressCntrl {

	    @GetMapping("/hii")
	    public String StudentAddress() {
	        return "Welcome to Spring Boot";
	    }
}

