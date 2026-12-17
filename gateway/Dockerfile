FROM hashicorp/consul-template:0.43.1 AS consul-template

FROM nginx:1.31.8-alpine

ENV NGINX_ENVSUBST_OUTPUT_DIR=/etc/nginx

COPY --from=consul-template /bin/consul-template /usr/local/bin/consul-template
COPY nginx/nginx.conf.template /etc/nginx/templates/nginx.conf.template
COPY nginx/proxy_common.conf /etc/nginx/proxy_common.conf
COPY nginx/upstreams.conf /etc/nginx/upstreams/upstreams.conf
COPY njs /etc/nginx/njs
COPY tests /etc/nginx/tests
COPY consul-template /etc/consul-template
COPY docker-entrypoint.sh /usr/local/bin/donatrack-entrypoint.sh

RUN chmod +x /usr/local/bin/donatrack-entrypoint.sh

ENTRYPOINT ["/usr/local/bin/donatrack-entrypoint.sh"]
