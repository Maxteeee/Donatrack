consul {
  address = "consul:8500"
  retry {
    enabled     = true
    attempts    = 0
    backoff     = "1s"
    max_backoff = "30s"
  }
}

template {
  source      = "/etc/consul-template/upstreams.ctmpl"
  destination = "/etc/nginx/upstreams/upstreams.conf"
  wait {
    min = "2s"
    max = "10s"
  }
  command = "nginx -t && nginx -s reload"
}
