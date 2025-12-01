function fn() {
  var env = karate.env; // get system property 'karate.env'
  karate.log('karate.env system property was:', env);
  
  if (!env) {
    env = 'dev';
  }
  
  var config = {
    baseUrl: 'https://reqres.in/api',
    apiKey: 'reqres-free-v1'
  };
  
  if (env == 'dev') {
    // configuración para desarrollo
    config.baseUrl = 'https://reqres.in/api';
  } else if (env == 'prod') {
    // configuración para producción (si aplica)
    config.baseUrl = 'https://reqres.in/api';
  }
  
  return config;
}
