#!/bin/bash
for i in $(find src/test/resources/sql/dev/*.sql) ; do
  mysql -uroot -proot admin_dev < ${i};
done
