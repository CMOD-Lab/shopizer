package com.salesmanager.shop.application.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import com.salesmanager.shop.admin.security.UserAuthenticationSuccessHandler;
import com.salesmanager.shop.admin.security.WebUserServices;
import com.salesmanager.shop.store.controller.customer.facade.CustomerFacade;
import com.salesmanager.shop.store.security.AuthenticationTokenFilter;
import com.salesmanager.shop.store.security.ServicesAuthenticationSuccessHandler;
import com.salesmanager.shop.store.security.admin.JWTAdminAuthenticationProvider;
import com.salesmanager.shop.store.security.admin.JWTAdminServicesImpl;
import com.salesmanager.shop.store.security.customer.JWTCustomerAuthenticationProvider;
import com.salesmanager.shop.store.security.services.CredentialsService;
import com.salesmanager.shop.store.security.services.CredentialsServiceImpl;

/**
 * Main entry point for security - admin - customer - auth - private - services
 *
 * @author dur9213
 *
 */
@Configuration
public class MultipleEntryPointsSecurityConfig {

	private static final String API_VERSION = "/api/v*";

	@Bean
	public AuthenticationTokenFilter authenticationTokenFilter() {
		return new AuthenticationTokenFilter();
	}

	@Bean
	public CredentialsService credentialsService() {
		return new CredentialsServiceImpl();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public UserAuthenticationSuccessHandler userAuthenticationSuccessHandler() {
		return new UserAuthenticationSuccessHandler();
	}

	@Bean
	public ServicesAuthenticationSuccessHandler servicesAuthenticationSuccessHandler() {
		return new ServicesAuthenticationSuccessHandler();
	}

	@Bean
	public CustomerFacade customerFacade() {
		return new com.salesmanager.shop.store.controller.customer.facade.CustomerFacadeImpl();
	}

	/**
	 * Ignored request paths across all entry points: shop (/, /error, /resources/**,
	 * /static/**, /services/public/**), the swagger-ui served by SpringDoc.
	 */
	@Bean
	public WebSecurityCustomizer webSecurityCustomizer() {
		return (web) -> web.ignoring()
			.requestMatchers(new AntPathRequestMatcher("/"),
				new AntPathRequestMatcher("/error"),
				new AntPathRequestMatcher("/resources/**"),
				new AntPathRequestMatcher("/static/**"),
				new AntPathRequestMatcher("/services/public/**"),
				new AntPathRequestMatcher("/swagger-ui.html"),
				new AntPathRequestMatcher("/swagger-ui/**"));
	}

	/**
	 * shop / customer
	 *
	 * @author dur9213
	 *
	 */
	@Configuration
	@Order(1)
	public static class CustomerConfigurationAdapter {

		@Autowired
		private UserDetailsService customerDetailsService;

		@Autowired
		private PasswordEncoder passwordEncoder;

		@Bean("customerAuthenticationManager")
		public AuthenticationManager customerAuthenticationManager() {
			DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customerDetailsService);
			provider.setPasswordEncoder(passwordEncoder);
			return new ProviderManager(provider);
		}

		@Bean
		public SecurityFilterChain customerSecurityFilterChain(HttpSecurity http) throws Exception {
			http
				.securityMatcher(new AntPathRequestMatcher("/shop/**"))
				.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(auth -> auth
					.requestMatchers(new AntPathRequestMatcher("/shop/")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/shop/**")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/shop/customer/logon*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/shop/customer/registration*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/shop/customer/logout*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/shop/customer/customLogon*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/shop/customer/denied*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/shop/customer/**")).hasRole("AUTH_CUSTOMER")
					.anyRequest().authenticated())
				.httpBasic(basic -> basic.authenticationEntryPoint(shopAuthenticationEntryPoint()))
				.logout(logout -> logout
					.logoutUrl("/shop/customer/logout")
					.logoutSuccessUrl("/shop/")
					.invalidateHttpSession(true)
					.deleteCookies("JSESSIONID")
					.invalidateHttpSession(false))
				.exceptionHandling(eh -> eh.accessDeniedPage("/shop/"));
			http.userDetailsService(customerDetailsService);
			return http.build();
		}

		@Bean
		public AuthenticationEntryPoint shopAuthenticationEntryPoint() {
			BasicAuthenticationEntryPoint entryPoint = new BasicAuthenticationEntryPoint();
			entryPoint.setRealmName("shop-realm");
			return entryPoint;
		}
	}

	/**
	 * services api v0
	 *
	 * @author dur9213
	 * @deprecated
	 *
	 */
	@Configuration
	@Order(2)
	public static class ServicesApiConfigurationAdapter {

		@Autowired
		private WebUserServices userDetailsService;

		@Autowired
		private ServicesAuthenticationSuccessHandler servicesAuthenticationSuccessHandler;

		@Bean
		public SecurityFilterChain servicesApiSecurityFilterChain(HttpSecurity http) throws Exception {
			http
				.securityMatcher(new AntPathRequestMatcher("/services/**"))
				.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(auth -> auth
					.requestMatchers(new AntPathRequestMatcher("/services/public/**")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/services/private/**")).hasRole("AUTH")
					.anyRequest().authenticated())
				.httpBasic(basic -> basic.authenticationEntryPoint(servicesAuthenticationEntryPoint()))
				.formLogin(form -> form.successHandler(servicesAuthenticationSuccessHandler));
			http.userDetailsService(userDetailsService);
			return http.build();
		}

		@Bean
		public AuthenticationEntryPoint servicesAuthenticationEntryPoint() {
			BasicAuthenticationEntryPoint entryPoint = new BasicAuthenticationEntryPoint();
			entryPoint.setRealmName("rest-customer-realm");
			return entryPoint;
		}
	}

	/**
	 * admin
	 *
	 * @author dur9213
	 *
	 */
	/**
	@Configuration
	@Order(3)
	public static class AdminConfigurationAdapter {

		@Autowired
		private WebUserServices userDetailsService;

		@Autowired
		private UserAuthenticationSuccessHandler userAuthenticationSuccessHandler;

		@Bean
		public SecurityFilterChain adminSecurityFilterChain(HttpSecurity http) throws Exception {
			http
				.securityMatcher(new AntPathRequestMatcher("/admin/**"))
				.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(auth -> auth
					.requestMatchers(new AntPathRequestMatcher("/admin/logon*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/admin/resources/**")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/admin/layout/**")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/admin/denied*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/admin/unauthorized*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/admin/users/resetPassword*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher("/admin/**")).hasRole("AUTH")
					.anyRequest().authenticated())
				.httpBasic(basic -> basic.authenticationEntryPoint(adminAuthenticationEntryPoint()))
				.formLogin(form -> form
					.usernameParameter("username").passwordParameter("password")
					.loginPage("/admin/logon.html")
					.loginProcessingUrl("/admin/performUserLogin")
					.successHandler(userAuthenticationSuccessHandler)
					.failureUrl("/admin/logon.html?login_error=true"))
				.logout(logout -> logout
					.logoutUrl("/admin/logout")
					.logoutSuccessUrl("/admin/home.html")
					.invalidateHttpSession(true))
				.exceptionHandling(eh -> eh.accessDeniedPage("/admin/denied.html"));
			http.userDetailsService(userDetailsService);
			return http.build();
		}

		@Bean
		public AuthenticationEntryPoint adminAuthenticationEntryPoint() {
			BasicAuthenticationEntryPoint entryPoint = new BasicAuthenticationEntryPoint();
			entryPoint.setRealmName("admin-realm");
			return entryPoint;
		}

	}
	**/

	/**
	 * api - private
	 *
	 * @author dur9213
	 *
	 */
	@Configuration
	@Order(5)
	public static class UserApiConfigurationAdapter {

		@Autowired
		private AuthenticationTokenFilter authenticationTokenFilter;

		@Autowired
		private JWTAdminServicesImpl jwtUserDetailsService;

		@Autowired
		private PasswordEncoder passwordEncoder;

		@Bean("jwtAdminAuthenticationManager")
		public AuthenticationManager jwtAdminAuthenticationManager() {
			DaoAuthenticationProvider dao = new DaoAuthenticationProvider(jwtUserDetailsService);
			dao.setPasswordEncoder(passwordEncoder);
			return new ProviderManager(dao, authenticationProvider());
		}

		@Bean
		public SecurityFilterChain userApiSecurityFilterChain(HttpSecurity http) throws Exception {
			http
				.securityMatcher(new AntPathRequestMatcher(API_VERSION + "/private/**"))
				.authorizeHttpRequests(auth -> auth
					.requestMatchers(new AntPathRequestMatcher(API_VERSION + "/private/login*")).permitAll()
					.requestMatchers(new AntPathRequestMatcher(API_VERSION + "/private/refresh")).permitAll()
					.requestMatchers(AntPathRequestMatcher.antMatcher(HttpMethod.OPTIONS, API_VERSION + "/private/**")).permitAll()
					.requestMatchers(new AntPathRequestMatcher(API_VERSION + "/private/**")).hasRole("AUTH")
					.anyRequest().authenticated())
				.httpBasic(basic -> basic.authenticationEntryPoint(apiAdminAuthenticationEntryPoint()))
				.addFilterAfter(authenticationTokenFilter, BasicAuthenticationFilter.class)
				.csrf(csrf -> csrf.disable());
			http.userDetailsService(jwtUserDetailsService);
			http.authenticationProvider(authenticationProvider());
			return http.build();
		}

		@Bean
		public AuthenticationProvider authenticationProvider() {
			JWTAdminAuthenticationProvider provider = new JWTAdminAuthenticationProvider();
			provider.setPasswordEncoder(passwordEncoder);
			provider.setUserDetailsService(jwtUserDetailsService);
			return provider;
		}

		@Bean
		public AuthenticationEntryPoint apiAdminAuthenticationEntryPoint() {
			BasicAuthenticationEntryPoint entryPoint = new BasicAuthenticationEntryPoint();
			entryPoint.setRealmName("api-admin-realm");
			return entryPoint;
		}
	}

	/**
	 * customer api
	 *
	 * @author dur9213
	 *
	 */
	@Configuration
	@Order(6)
	public static class CustomeApiConfigurationAdapter {

		@Autowired
		private AuthenticationTokenFilter authenticationTokenFilter;

		@Autowired
		private UserDetailsService jwtCustomerDetailsService;

		@Autowired
		private PasswordEncoder passwordEncoder;

		@Bean("jwtCustomerAuthenticationManager")
		public AuthenticationManager jwtCustomerAuthenticationManager() {
			DaoAuthenticationProvider provider = new DaoAuthenticationProvider(jwtCustomerDetailsService);
			provider.setPasswordEncoder(passwordEncoder);
			return new ProviderManager(provider);
		}

		@Bean
		public SecurityFilterChain customeApiSecurityFilterChain(HttpSecurity http) throws Exception {
			http
				.securityMatcher(new AntPathRequestMatcher(API_VERSION + "/auth/**"))
				.authorizeHttpRequests(auth -> auth
					.requestMatchers(new AntPathRequestMatcher(API_VERSION + "/auth/refresh")).permitAll()
					.requestMatchers(new AntPathRequestMatcher(API_VERSION + "/auth/login")).permitAll()
					.requestMatchers(new AntPathRequestMatcher(API_VERSION + "/auth/register")).permitAll()
					.requestMatchers(AntPathRequestMatcher.antMatcher(HttpMethod.OPTIONS, API_VERSION + "/auth/**")).permitAll()
					.requestMatchers(new AntPathRequestMatcher(API_VERSION + "/auth/**")).hasRole("AUTH_CUSTOMER")
					.anyRequest().authenticated())
				.httpBasic(basic -> basic.authenticationEntryPoint(apiCustomerAuthenticationEntryPoint()))
				.csrf(csrf -> csrf.disable())
				.addFilterAfter(authenticationTokenFilter, BasicAuthenticationFilter.class);
			http.userDetailsService(jwtCustomerDetailsService);
			return http.build();
		}

		@Bean
		public AuthenticationProvider authenticationProvider() {
			JWTCustomerAuthenticationProvider provider = new JWTCustomerAuthenticationProvider();
			provider.setPasswordEncoder(passwordEncoder);
			provider.setUserDetailsService(jwtCustomerDetailsService);
			return provider;
		}

		@Bean
		public AuthenticationEntryPoint apiCustomerAuthenticationEntryPoint() {
			BasicAuthenticationEntryPoint entryPoint = new BasicAuthenticationEntryPoint();
			entryPoint.setRealmName("api-customer-realm");
			return entryPoint;
		}
	}
}
